package io.github.initdv.lectura;

import android.app.Activity;
import android.app.Instrumentation;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Picture;
import android.media.MediaMetadataRetriever;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import java.io.File;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

/**
 * Sûreté du cache de l’hologramme à l’export ({@link HoloExportCache}, N validé = 2) : aucune image de la vidéo ne
 * mélange deux états de l’hologramme.
 *
 * L’hologramme de test occupe toute sa zone : un SVG plein, d’une couleur par état, quatre états en boucle. Un
 * changement d’état a lieu à chaque CHANGE_EVERY images enregistrées (ordre fixe, donc déterministe). L’encodeur est
 * ralenti volontairement ({@link MediaExport.Recording#testEncodeDelayMs}) : le fil d’interface réécrit alors les
 * bitmaps du cache pendant que l’encodeur les lit, ce qui est la situation à risque.
 *
 * La vidéo est relue image par image ({@link MediaMetadataRetriever}). Dans la zone de l’hologramme, chaque image doit
 * être uniforme : une couleur d’état, ou le fond (image pas encore chargée). Une image où deux couleurs se mêlent, ou
 * une couleur inconnue, est un échec. Un état en retard de quelques images n’est pas un mélange.
 */
public final class HoloCacheSafetyChecks extends Instrumentation {
    private static final int W = 1280, H = 720, FPS = 30;
    private static final int SECONDS = 5;
    private static final int CHANGE_EVERY = 6;
    private static final long ENCODE_DELAY_MS = 60;
    private static final int TOL = 48;
    private static final int BACKGROUND = Color.rgb(16, 32, 48);
    private static final int[] STATES = {Color.rgb(255, 0, 0), Color.rgb(0, 200, 0), Color.rgb(0, 64, 255), Color.rgb(255, 210, 0)};
    private static final int MIN_FRAMES = 30;
    private static final int GRID = 32;

    @Override public void onCreate(Bundle args) { start(); }

    @Override public void onStart() {
        Bundle out = new Bundle();
        int code = Activity.RESULT_OK;
        StringBuilder log = new StringBuilder();
        final Activity[] host = new Activity[1];
        try {
            Activity started = startActivitySync(new Intent(getTargetContext(), MainActivity.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
            host[0] = started;
            waitForIdleSync();
            final HoloView[] holder = new HoloView[1];
            runOnMainSync(() -> holder[0] = HoloCostChecks.offscreenView(started, W / 2, H));
            File dir = new File(getTargetContext().getCacheDir(), "holo-securite");
            dir.mkdirs();
            Result result = run(holder[0], dir);
            log.append("\nLECTURA_OK holo-securite : ").append(SECONDS).append(" s, 720p, hologramme plein par état, encodeur ralenti de ")
                .append(ENCODE_DELAY_MS).append(" ms par image, changement d’état toutes les ").append(CHANGE_EVERY).append(" images enregistrées.");
            log.append(result.text);
            if (result.mixed > 0) {
                log.append("\nLECTURA_ERROR holo-securite : ").append(result.mixed).append(" image(s) mélangent deux états : ").append(result.firstBad);
            } else if (result.frames < MIN_FRAMES || result.states.size() < 3) {
                log.append("\nLECTURA_ERROR holo-securite : test insuffisant : ").append(result.frames).append(" images lues, ")
                    .append(result.states.size()).append(" états vus (3 au moins)");
            } else {
                log.append("\nLECTURA_OK holo-securite : aucune image ne mélange deux états (")
                    .append(result.frames).append(" images lues, ").append(result.states.size()).append(" états, ")
                    .append(result.background).append(" images de fond avant chargement).");
            }
            log.append("\nLECTURA_OK holo-securite : fin des mesures");
            log.append("\nLECTURA_COMPLETE");
        } catch (Throwable e) {
            code = Activity.RESULT_CANCELED;
            log.append("\nLECTURA_ERROR holo-securite : ").append(HoloCostChecks.oneLine(e));
        } finally {
            MediaExport.Recording.testEncodeDelayMs = 0;
            if (host[0] != null) {
                try {
                    runOnMainSync(host[0]::finish);
                } catch (Throwable ignored) {
                    // Fin de l’activité seulement ; le résultat est déjà écrit.
                }
            }
        }
        out.putString("stream", log + "\n");
        finish(code, out);
    }

    /** Résultat de la relecture : images, fond, états vus, images qui mélangent deux états. */
    private static final class Result {
        String text = "";
        int frames, background, mixed;
        final Set<Integer> states = new HashSet<>();
        String firstBad = "";
    }

    private Result run(HoloView view, File dir) throws Exception {
        MediaExport.Recording r = new MediaExport.Recording(W, H, dir, null, FPS);
        CountDownLatch started = new CountDownLatch(1);
        ExecutorService worker = Executors.newSingleThreadExecutor();
        File file = null;
        Result result = new Result();
        MediaExport.Recording.testEncodeDelayMs = ENCODE_DELAY_MS;
        try {
            Future<File> task = worker.submit(() -> r.run("mp4", started::countDown));
            if (!started.await(20, TimeUnit.SECONDS)) throw new IllegalStateException("encodeur non démarré");
            final HoloExportCache cache = new HoloExportCache(view, W / 2, H);
            final double slotMs = 1000.0 / FPS;
            final long total = SECONDS * 1_000_000L;
            final CountDownLatch finished = new CountDownLatch(1);
            final long[] t0 = {0};
            final int[] taken = {0};
            final int[] changedAt = {-1};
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
                // Changement d’état sur une image enregistrée donnée : ordre fixe, donc déterministe.
                if (taken[0] % CHANGE_EVERY == 0 && taken[0] != changedAt[0]) {
                    changedAt[0] = taken[0];
                    int state = (taken[0] / CHANGE_EVERY) % STATES.length;
                    view.show(svg(STATES[state]), false);
                }
                if (r.submit(now, p -> record(p, cache, slotMs))) taken[0]++;
                handler.postDelayed(tick[0], 1);
            };
            runOnMainSync(() -> tick[0].run());
            if (!finished.await(SECONDS + 60, TimeUnit.SECONDS)) throw new IllegalStateException("export bloqué");
            file = task.get(180, TimeUnit.SECONDS);
            MediaExport.Recording.testEncodeDelayMs = 0;
            result.text = String.format(Locale.ROOT,
                "%nLECTURA_OK holo-securite : images encodées %d · images sautées %d · images enregistrées %d%n    %s%n    %s",
                r.encodedFrames(), r.skippedFrames(), taken[0], cache.summary(), r.timings());
            verify(file, result);
            return result;
        } finally {
            MediaExport.Recording.testEncodeDelayMs = 0;
            worker.shutdownNow();
            if (file != null) file.delete();
        }
    }

    /** Relit chaque image de la vidéo et vérifie la zone de l’hologramme. */
    private static void verify(File file, Result result) throws Exception {
        MediaMetadataRetriever mmr = new MediaMetadataRetriever();
        try {
            mmr.setDataSource(file.getPath());
            long durationMs = Long.parseLong(mmr.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION));
            for (int k = 0; ; k++) {
                long us = (long) ((k + 0.5) * 1_000_000.0 / FPS);
                if (us / 1000 >= durationMs) break;
                Bitmap frame = mmr.getFrameAtTime(us, MediaMetadataRetriever.OPTION_CLOSEST);
                if (frame == null) continue;
                result.frames++;
                checkFrame(frame, k, result);
                frame.recycle();
            }
        } finally {
            mmr.release();
        }
    }

    /** Zone droite de l’image (là où est l’hologramme) : une couleur uniforme, d’un état ou du fond. */
    private static void checkFrame(Bitmap frame, int index, Result result) {
        int w = frame.getWidth(), h = frame.getHeight();
        int left = w / 2 + 16, right = w - 16, top = 16, bottom = h - 16;
        List<Integer> samples = new ArrayList<>();
        for (int j = 0; j < GRID; j++) {
            for (int i = 0; i < GRID; i++) {
                int x = left + (right - left) * i / (GRID - 1);
                int y = top + (bottom - top) * j / (GRID - 1);
                samples.add(frame.getPixel(Math.min(x, right - 1), Math.min(y, bottom - 1)));
            }
        }
        int reference = samples.get(samples.size() / 2);
        boolean uniform = true;
        for (int c : samples) {
            if (!near(c, reference)) {
                uniform = false;
                break;
            }
        }
        if (!uniform) {
            result.mixed++;
            if (result.firstBad.isEmpty()) result.firstBad = "image " + index + " (couleurs mêlées, zone " + describe(samples) + ")";
            return;
        }
        for (int s = 0; s < STATES.length; s++) {
            if (near(reference, STATES[s])) {
                result.states.add(s);
                return;
            }
        }
        if (near(reference, BACKGROUND)) {
            result.background++;
            return;
        }
        result.mixed++;
        if (result.firstBad.isEmpty()) result.firstBad = "image " + index + " (couleur inconnue " + hex(reference) + ")";
    }

    private static String describe(List<Integer> samples) {
        Set<String> colours = new HashSet<>();
        for (int c : samples) colours.add(hex(c));
        return colours.size() + " couleurs";
    }

    private static boolean near(int a, int b) {
        return Math.abs(Color.red(a) - Color.red(b)) <= TOL
            && Math.abs(Color.green(a) - Color.green(b)) <= TOL
            && Math.abs(Color.blue(a) - Color.blue(b)) <= TOL;
    }

    private static String hex(int c) {
        return String.format(Locale.ROOT, "#%02x%02x%02x", Color.red(c), Color.green(c), Color.blue(c));
    }

    /** SVG plein : une seule couleur sur toute la zone (640 × 720, la moitié droite du 720p). */
    private static byte[] svg(int colour) {
        return ("<svg xmlns=\"http://www.w3.org/2000/svg\" viewBox=\"0 0 640 720\"><rect width=\"640\" height=\"720\" fill=\""
            + hex(colour) + "\"/></svg>").getBytes(java.nio.charset.StandardCharsets.UTF_8);
    }

    /** Scène : fond et texte à gauche ; l’hologramme à droite par le cache de l’export. */
    private static void record(Picture p, HoloExportCache cache, double slotMs) {
        long t0 = System.nanoTime();
        Canvas c = p.beginRecording(W, H);
        c.drawColor(BACKGROUND);
        Paint text = new Paint(Paint.ANTI_ALIAS_FLAG);
        text.setTextSize(22);
        text.setColor(Color.rgb(200, 230, 200));
        for (int line = 0; line < 30; line++) {
            c.drawText("[  ok  ] cœur " + line + " tension 1.2 V", 16, 30 + line * 24, text);
        }
        cache.draw(c, W / 2f, 0, 1f, slotMs);
        p.endRecording();
        cache.frameDone((System.nanoTime() - t0) / 1e6);
    }
}
