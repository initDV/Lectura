package io.github.initdv.lectura;

import android.app.Activity;
import android.app.Instrumentation;
import android.content.Intent;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Picture;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.widget.FrameLayout;
import java.io.File;
import java.util.Locale;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

/**
 * Mesure des cadences sur l’émulateur (aucun code livré).
 * A : planificateur d’écran, ancien réglage (26 ms) contre 30 et 60 i/s, 6 s chacun.
 * B : file d’export réelle (MediaExport.Recording, encodeur de l’émulateur), 30 s à 30 et 60 i/s, scène synthétique.
 * Les chiffres de l’émulateur ne valent pas ceux du téléphone : le diagnostic de l’application donne ceux-là.
 */
public final class CadenceChecks extends Instrumentation {
    private static final int BG = 0xff102030;
    private static final int W = 1280, H = 720;

    @Override public void onCreate(Bundle args) { start(); }

    @Override public void onStart() {
        Bundle out = new Bundle();
        int code = Activity.RESULT_OK;
        StringBuilder log = new StringBuilder();
        try {
            Activity a = startActivitySync(new Intent(getTargetContext(), MainActivity.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
            waitForIdleSync();
            log.append("\nLECTURA_OK cadence-mesure planificateur (émulateur, 6 s par réglage) :");
            log.append(schedule(a, "ancien réglage 26 ms", 26, 33.3));
            log.append(schedule(a, "affichage 30 i/s (29 ms)", FrameCadence.delayFor(FrameCadence.intervalMs(30, 60)), 33.3));
            log.append(schedule(a, "affichage 60 i/s (13 ms)", FrameCadence.delayFor(FrameCadence.intervalMs(60, 60)), 16.7));
            log.append(paced(a, "cadenceur 30 i/s (battements)", 30, 33.3));
            log.append(paced(a, "cadenceur 60 i/s (battements)", 60, 16.7));
            log.append("\nLECTURA_OK cadence-mesure export (file réelle, scène synthétique, 720p, 30 s) :");
            log.append(exportRun(30));
            log.append(exportRun(60));
            log.append(adaptiveRun());
            log.append("\nLECTURA_OK cadence-mesure : fin des mesures");
            log.append("\nLECTURA_COMPLETE");
            runOnMainSync(a::finish);
        } catch (Throwable e) {
            code = Activity.RESULT_CANCELED;
            log.append("\nLECTURA_ERROR cadence-mesure : ").append(android.util.Log.getStackTraceString(e));
        }
        out.putString("stream", log + "\n");
        finish(code, out);
    }

    /** Un planificateur qui redessine à chaque délai, comme Stage : les instants de dessin sont mesurés. */
    private String schedule(Activity a, String label, long delay, double expectedMs) throws Exception {
        final FrameCadence.Stats stats = new FrameCadence.Stats(1000);
        final boolean[] running = {true};
        final View[] probe = new View[1];
        runOnMainSync(() -> {
            FrameLayout layer = new FrameLayout(a);
            View v = new View(a) {
                private final Runnable redraw = this::invalidate;
                @Override protected void onDraw(Canvas c) {
                    removeCallbacks(redraw);
                    stats.mark(System.nanoTime() / 1e6);
                    c.drawColor(BG);
                    if (running[0]) postOnAnimationDelayed(redraw, delay);
                }
            };
            layer.addView(v, new FrameLayout.LayoutParams(10, 10, Gravity.LEFT | Gravity.TOP));
            a.addContentView(layer, new FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT));
            probe[0] = v;
            v.invalidate();
        });
        Thread.sleep(6000);
        String result = "\nLECTURA_OK cadence-mesure " + label + " : " + summary(stats, expectedMs);
        running[0] = false;
        Thread.sleep(300);
        return result;
    }

    /** Cadenceur calé sur les battements (FrameCadence.Pacer) : un passage par battement, dessin si l’intervalle est écoulé. */
    private String paced(Activity a, String label, int fps, double expectedMs) throws Exception {
        final FrameCadence.Stats stats = new FrameCadence.Stats(1000);
        final FrameCadence.Pacer pacer = new FrameCadence.Pacer(FrameCadence.intervalMs(fps, 60));
        final boolean[] running = {true};
        runOnMainSync(() -> {
            FrameLayout layer = new FrameLayout(a);
            final Runnable[] tick = new Runnable[1];
            View v = new View(a) {
                @Override protected void onDraw(Canvas c) {
                    stats.mark(System.nanoTime() / 1e6);
                    c.drawColor(BG);
                }
            };
            tick[0] = () -> {
                if (!running[0]) return;
                if (pacer.due(System.nanoTime() / 1e6)) v.invalidate();
                v.postOnAnimation(tick[0]);
            };
            layer.addView(v, new FrameLayout.LayoutParams(10, 10, Gravity.LEFT | Gravity.TOP));
            a.addContentView(layer, new FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT));
            v.postOnAnimation(tick[0]);
        });
        Thread.sleep(6000);
        String result = "\nLECTURA_OK cadence-mesure " + label + " : " + summary(stats, expectedMs);
        running[0] = false;
        Thread.sleep(300);
        return result;
    }

    private static String summary(FrameCadence.Stats stats, double expectedMs) {
        double now = System.nanoTime() / 1e6;
        FrameCadence.Stats.Summary s = stats.summary(now, 1e12, expectedMs);
        return String.format(Locale.ROOT, "moyenne %.1f i/s · plus basse %.1f i/s · plus haute %.1f i/s · trous %d · %d dessins",
            s.fps, s.minFps, s.maxFps, s.holes, s.frames);
    }

    /** Export de {@code seconds} secondes à {@code fps} : la boucle prend une image à chaque tour de la grille. */
    private String exportRun(int fps) throws Exception {
        File dir = new File(getTargetContext().getCacheDir(), "cadence-" + fps);
        dir.mkdirs();
        MediaExport.Recording r = new MediaExport.Recording(W, H, dir, null, fps);
        CountDownLatch started = new CountDownLatch(1);
        ExecutorService worker = Executors.newSingleThreadExecutor();
        try {
            Future<File> task = worker.submit(() -> r.run("mp4", started::countDown));
            if (!started.await(20, TimeUnit.SECONDS)) return "\nLECTURA_ERROR cadence-mesure export " + fps + " i/s : encodeur non démarré";
            final int seconds = 30;
            long total = seconds * 1_000_000L;
            long t0 = System.nanoTime();
            int taken = 0;
            while (true) {
                long now = (System.nanoTime() - t0) / 1000;
                if (now >= total) break;
                final long at = now;
                if (r.submit(now, p -> draw(p, at))) taken++;
                Thread.sleep(1);
            }
            r.end(total);
            task.get(180, TimeUnit.SECONDS);
            int encoded = r.encodedFrames();
            return String.format(Locale.ROOT,
                "%nLECTURA_OK cadence-mesure export %d i/s : images encodées %d (%.1f i/s réels sur %d s) · images sautées %d · images prises %d",
                fps, encoded, encoded / (double) seconds, seconds, r.skippedFrames(), taken);
        } finally {
            worker.shutdownNow();
        }
    }

    /**
     * Export automatique (décideur réel, encodeur réel) : départ à 60, mais l’appareil simulé ne dessine que
     * 40 images par seconde. Le décideur doit descendre ; la vidéo doit rester régulière dans chaque segment.
     */
    private String adaptiveRun() throws Exception {
        File dir = new File(getTargetContext().getCacheDir(), "cadence-auto");
        dir.mkdirs();
        MediaExport.Recording r = new MediaExport.Recording(W, H, dir, null, 60);
        r.enableAutomatic();
        CountDownLatch started = new CountDownLatch(1);
        ExecutorService worker = Executors.newSingleThreadExecutor();
        try {
            Future<File> task = worker.submit(() -> r.run("mp4", started::countDown));
            if (!started.await(20, TimeUnit.SECONDS)) return "\nLECTURA_ERROR cadence-mesure export automatique : encodeur non démarré";
            final int seconds = 30;
            long total = seconds * 1_000_000L;
            long t0 = System.nanoTime();
            long nextAllowed = 0;
            while (true) {
                long now = (System.nanoTime() - t0) / 1000;
                if (now >= total) break;
                r.evaluate(now, () -> 0);
                if (now >= nextAllowed) {
                    // Capacité simulée : au plus 40 dessins par seconde.
                    r.submit(now, p -> draw(p, now));
                    nextAllowed = now + 25_000;
                }
                Thread.sleep(1);
            }
            r.end(total);
            task.get(180, TimeUnit.SECONDS);
            return String.format(Locale.ROOT,
                "%nLECTURA_OK cadence-mesure export automatique (départ 60, capacité simulée 40 i/s, 30 s) : images encodées %d · images sautées %d · bascules %d · cadence finale %d i/s",
                r.encodedFrames(), r.skippedFrames(), r.switches(), r.fps);
        } finally {
            worker.shutdownNow();
        }
    }

    /** Scène synthétique : des formes qui bougent, pour que chaque image soit différente. */
    private static void draw(Picture p, long us) {
        Canvas c = p.beginRecording(W, H);
        c.drawColor(BG);
        float x = (us / 1000f) % W;
        c.drawCircle(x, H / 2f, 60, paint(Color.rgb(255, 120, 40)));
        c.drawRect(W - x, 40, W - x + 120, 160, paint(Color.rgb(80, 200, 255)));
        p.endRecording();
    }

    private static android.graphics.Paint paint(int color) {
        android.graphics.Paint paint = new android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG);
        paint.setColor(color);
        return paint;
    }
}
