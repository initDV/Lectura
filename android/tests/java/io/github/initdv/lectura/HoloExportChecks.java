package io.github.initdv.lectura;

import android.app.Activity;
import android.app.Instrumentation;
import android.content.Intent;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Picture;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import java.io.File;
import java.util.Locale;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.List;

/**
 * Export réel (MediaExport.Recording, encodeur de l’émulateur) : terminal à gauche, hologramme à droite, 720p, 20 s.
 *
 * La scène est dessinée et soumise sur le fil d’interface, comme l’application. L’hologramme passe par
 * {@link HoloExportCache} (le même code que Stage) et change toutes les 2 s entre trois hologrammes du domaine.
 *
 * Comparaison : 60 i/s avec un rafraîchissement de l’hologramme à chaque image (N = 1, l’ancien comportement),
 * puis toutes les 2 et 3 images, puis la valeur validée (N = 2, {@link HoloExportCache#EVERY}) ; et 30 i/s
 * avec N = 1. Pour chaque run : images encodées, cadence réelle, images sautées, rafraîchissements, temps par étape.
 */
public final class HoloExportChecks extends Instrumentation {
    private static final int W = 1280, H = 720;
    private static final int SECONDS = 20;
    private static final String[] HOLOS = {"cpu-013", "cpu-020", "cpu-062"};
    private static final long SWAP_US = 2_000_000L;

    @Override public void onCreate(Bundle args) { start(); }

    @Override public void onStart() {
        Bundle out = new Bundle();
        int code = Activity.RESULT_OK;
        StringBuilder log = new StringBuilder();
        try {
            File zip = HoloCostChecks.installedPack(getTargetContext());
            List<HoloCostChecks.Holo> all = HoloCostChecks.readHolograms(zip);
            byte[][] svgs = new byte[HOLOS.length][];
            for (int i = 0; i < HOLOS.length; i++) {
                svgs[i] = null;
                HoloCostChecks.Holo h = HoloCostChecks.find(all, HOLOS[i]);
                if (h != null) svgs[i] = h.svg;
                if (svgs[i] == null) svgs[i] = all.get(i).svg;
            }
            Activity a = startActivitySync(new Intent(getTargetContext(), MainActivity.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
            waitForIdleSync();
            final HoloView[] view = new HoloView[1];
            final int hw = W / 2, hh = H;
            runOnMainSync(() -> view[0] = HoloCostChecks.offscreenView(a, hw, hh));
            log.append("\nLECTURA_OK holo-export : ").append(SECONDS).append(" s, 720p, terminal à gauche, hologramme ")
                .append(hw).append(" × ").append(hh).append(" à droite, hologrammes ").append(java.util.Arrays.toString(HOLOS));
            // Trois runs à 60 i/s (N fixe 1, 2, 3) et automatique ; 30 i/s à N = 1 (la référence du palier 30).
            // Ancien chemin : l’hologramme est dessiné dans le Picture, rastérisé sur le fil de l’encodeur (fixed = -1).
            log.append(run(view[0], svgs, 60, -1, "ancien chemin (dans le Picture)"));
            log.append(run(view[0], svgs, 60, 1, "N = 1 (chaque image)"));
            log.append(run(view[0], svgs, 60, 2, "N = 2"));
            log.append(run(view[0], svgs, 60, 3, "N = 3"));
            log.append(run(view[0], svgs, 60, 0, "valeur validée (N = 2 par défaut)"));
            log.append(run(view[0], svgs, 30, 1, "N = 1"));
            log.append("\nLECTURA_OK holo-export : fin des mesures");
            log.append("\nLECTURA_COMPLETE");
            runOnMainSync(a::finish);
        } catch (Throwable e) {
            code = Activity.RESULT_CANCELED;
            log.append("\nLECTURA_ERROR holo-export : ").append(HoloCostChecks.oneLine(e));
        }
        out.putString("stream", log + "\n");
        finish(code, out);
    }

    /**
     * Un export complet. {@code fixed} : N imposé (1 à 3), ou 0 pour la décision automatique du cache.
     * La boucle tourne sur le fil d’interface (Handler, 1 ms) ; {@code submit} ne prend une image que sur la grille.
     */
    private String run(HoloView view, byte[][] svgs, int fps, int fixed, String label) throws Exception {
        File dir = new File(getTargetContext().getCacheDir(), "holo-export-" + fps + "-" + fixed);
        dir.mkdirs();
        MediaExport.Recording r = new MediaExport.Recording(W, H, dir, null, fps);
        CountDownLatch started = new CountDownLatch(1);
        ExecutorService worker = Executors.newSingleThreadExecutor();
        try {
            Future<File> task = worker.submit(() -> r.run("mp4", started::countDown));
            if (!started.await(20, TimeUnit.SECONDS)) return "\nLECTURA_ERROR holo-export " + fps + " i/s : encodeur non démarré";
            final HoloExportCache cache = fixed < 0 ? null : new HoloExportCache(view, W / 2, H);
            if (cache != null) cache.fixEvery(fixed);
            final double slotMs = 1000.0 / fps;
            final long total = SECONDS * 1_000_000L;
            // Hologramme initial, chargé avant le début de la mesure.
            runOnMainSync(() -> view.show(svgs[0], false));
            Thread.sleep(900);
            final CountDownLatch finished = new CountDownLatch(1);
            final long[] taken = {0};
            final long[] t0 = {0};
            final int[] swaps = {0};
            final long[] nextSwap = {0};
            final Handler handler = new Handler(Looper.getMainLooper());
            final Runnable[] tick = new Runnable[1];
            tick[0] = () -> {
                if (t0[0] == 0) t0[0] = System.nanoTime() / 1000;
                long now = System.nanoTime() / 1000 - t0[0];
                if (now >= total) {
                    r.end(total);
                    finished.countDown();
                    return;
                }
                if (now >= nextSwap[0]) {
                    swaps[0]++;
                    view.show(svgs[swaps[0] % svgs.length], false);
                    nextSwap[0] = now + SWAP_US;
                }
                if (r.submit(now, p -> record(p, view, cache, slotMs))) taken[0]++;
                handler.postDelayed(tick[0], 1);
            };
            runOnMainSync(() -> tick[0].run());
            if (!finished.await(SECONDS + 60, TimeUnit.SECONDS)) return "\nLECTURA_ERROR holo-export " + fps + " i/s : export bloqué";
            task.get(180, TimeUnit.SECONDS);
            int encoded = r.encodedFrames();
            String holo = cache == null ? "hologramme : ancien chemin, sans cache" : cache.summary();
            return String.format(Locale.ROOT,
                "%nLECTURA_OK holo-export %d i/s, %s : images encodées %d (%.1f i/s réels) · images sautées %d · images prises %d%n    %s%n    étapes : %s%n    %s",
                fps, label, encoded, encoded / (double) SECONDS, r.skippedFrames(), taken[0], holo,
                r.timings(), r.fluency());
        } finally {
            worker.shutdownNow();
        }
    }

    /** Scène : terminal à gauche (texte qui s’écrit, 30 lignes), hologramme à droite par {@link HoloExportCache}. */
    private static void record(Picture p, HoloView view, HoloExportCache cache, double slotMs) {
        long t0 = System.nanoTime();
        Canvas c = p.beginRecording(W, H);
        c.drawColor(Color.rgb(16, 32, 48));
        Paint text = new Paint(Paint.ANTI_ALIAS_FLAG);
        text.setTypeface(android.graphics.Typeface.MONOSPACE);
        text.setTextSize(22);
        text.setColor(Color.rgb(200, 230, 200));
        for (int line = 0; line < 30; line++) {
            c.drawText("[  ok  ] cœur " + line + " tension 1.2 V · cache L3 " + (line * 37 % 100) + "%", 0, 0, text);
        }
        for (int line = 0; line < 30; line++) {
            c.drawText("LSU load/store ligne " + line + " " + (line * 13 % 97), 16, 30 + line * 24, text);
        }
        if (cache == null) {
            // Ancien chemin : la WebView est dessinée dans le Picture, donc rastérisée plus tard, sur le fil de l’encodeur.
            c.save();
            c.translate(W / 2f, 0);
            view.draw(c);
            c.restore();
            p.endRecording();
            return;
        }
        cache.draw(c, W / 2f, 0, 1f, slotMs);
        p.endRecording();
        cache.frameDone((System.nanoTime() - t0) / 1e6);
    }
}
