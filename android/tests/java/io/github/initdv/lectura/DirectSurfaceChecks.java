package io.github.initdv.lectura;

import android.app.Activity;
import android.app.Instrumentation;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Picture;
import android.media.MediaCodec;
import android.media.MediaCodecInfo;
import android.media.MediaFormat;
import android.os.Bundle;
import android.view.Surface;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;

/**
 * Expérience (aucun code livré) : dessin matériel direct sur la surface d’entrée d’un encodeur, face au chemin actuel
 * (Picture, puis rastérisation dans un bitmap, puis envoi à l’encodeur).
 *
 * Même scène des deux côtés : terminal à gauche (60 lignes de texte) et hologramme CPU-013 à droite, dessiné par
 * {@link HoloView} à chaque image (le cas le plus lourd : pas de cache). 720p, {@link #FRAMES} images par chemin.
 *
 * A (actuel) : scène dans un Picture (enregistrement), puis Picture rastérisé dans un bitmap. L’envoi GL à l’encodeur
 * n’est pas inclus : il est mesuré séparément dans les exports (« transfert GL »).
 * B (direct) : scène dessinée dans le canevas matériel de la surface d’entrée (lockHardwareCanvas), puis unlockCanvasAndPost.
 * Les deux chemins se font sur le fil d’interface. Le résultat « impossible » indique que B n’est pas utilisable sur cet appareil.
 */
public final class DirectSurfaceChecks extends Instrumentation {
    private static final int W = 1280, H = 720;
    private static final int FRAMES = 120;
    private static final String HOLO = "cpu-013";

    @Override public void onCreate(Bundle args) { start(); }

    @Override public void onStart() {
        Bundle out = new Bundle();
        int code = Activity.RESULT_OK;
        StringBuilder log = new StringBuilder();
        MediaCodec codec = null;
        Surface surface = null;
        Drainer drainer = null;
        try {
            byte[] svg = null;
            List<HoloCostChecks.Holo> all = HoloCostChecks.readHolograms(HoloCostChecks.installedPack(getTargetContext()));
            HoloCostChecks.Holo chosen = HoloCostChecks.find(all, HOLO);
            if (chosen != null) svg = chosen.svg;
            if (svg == null) throw new IllegalStateException(HOLO + " absent du pack");
            Activity a = startActivitySync(new Intent(getTargetContext(), MainActivity.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
            waitForIdleSync();
            final HoloView[] view = new HoloView[1];
            final byte[] holoSvg = svg;
            runOnMainSync(() -> {
                view[0] = HoloCostChecks.offscreenView(a, W / 2, H);
                view[0].show(holoSvg, false);
            });
            Thread.sleep(800);
            // Chemin A : Picture puis bitmap.
            final double[] record = new double[FRAMES], raster = new double[FRAMES];
            final Bitmap bitmap = Bitmap.createBitmap(W, H, Bitmap.Config.ARGB_8888);
            final Throwable[] errorA = new Throwable[1];
            for (int i = 0; i < FRAMES && errorA[0] == null; i++) {
                final int idx = i;
                runOnMainSync(() -> {
                    try {
                        long t0 = System.nanoTime();
                        Picture p = new Picture();
                        Canvas c = p.beginRecording(W, H);
                        scene(c, view[0]);
                        p.endRecording();
                        record[idx] = (System.nanoTime() - t0) / 1e6;
                        long t1 = System.nanoTime();
                        new Canvas(bitmap).drawPicture(p);
                        raster[idx] = (System.nanoTime() - t1) / 1e6;
                    } catch (Throwable e) {
                        errorA[0] = e;
                    }
                });
            }
            bitmap.recycle();
            if (errorA[0] != null) throw new IllegalStateException("chemin A : " + errorA[0], errorA[0]);
            log.append(String.format(Locale.ROOT,
                "%nLECTURA_OK surface-directe A (actuel, sans envoi GL) : enregistrement %.1f ms + rastérisation %.1f ms = %.1f ms par image (médiane de %d)",
                median(record), median(raster), median(record) + median(raster), FRAMES));
            // Chemin B : canevas matériel de la surface d’entrée d’un encodeur AVC réel.
            MediaFormat f = MediaFormat.createVideoFormat("video/avc", W, H);
            f.setInteger(MediaFormat.KEY_COLOR_FORMAT, MediaCodecInfo.CodecCapabilities.COLOR_FormatSurface);
            f.setInteger(MediaFormat.KEY_BIT_RATE, 6_000_000);
            f.setInteger(MediaFormat.KEY_FRAME_RATE, 60);
            f.setInteger(MediaFormat.KEY_I_FRAME_INTERVAL, 1);
            codec = MediaCodec.createEncoderByType("video/avc");
            codec.configure(f, null, null, MediaCodec.CONFIGURE_FLAG_ENCODE);
            surface = codec.createInputSurface();
            codec.start();
            drainer = new Drainer(codec);
            drainer.start();
            final double[] direct = new double[FRAMES];
            final Surface target = surface;
            int done = 0;
            String failure = null;
            for (int i = 0; i < FRAMES && failure == null; i++) {
                final int idx = i;
                final Throwable[] errorB = new Throwable[1];
                runOnMainSync(() -> {
                    try {
                        long t0 = System.nanoTime();
                        Canvas c = target.lockHardwareCanvas();
                        try {
                            scene(c, view[0]);
                        } finally {
                            target.unlockCanvasAndPost(c);
                        }
                        direct[idx] = (System.nanoTime() - t0) / 1e6;
                    } catch (Throwable e) {
                        errorB[0] = e;
                    }
                });
                if (errorB[0] != null) failure = errorB[0].getClass().getSimpleName() + " : " + errorB[0].getMessage();
                else done++;
            }
            if (failure == null) {
                log.append(String.format(Locale.ROOT,
                    "%nLECTURA_OK surface-directe B (matériel direct, encodeur AVC) : %.1f ms par image (médiane de %d, p90 %.1f ms)",
                    median(direct), done, percentile(direct, 0.9)));
            } else {
                log.append("\nLECTURA_OK surface-directe B (matériel direct) : impossible sur cet appareil après " + done + " images : " + failure);
            }
            log.append("\nLECTURA_OK surface-directe : " + FRAMES + " images par chemin, 720p, terminal et hologramme " + HOLO + " à chaque image.");
            log.append("\nLECTURA_OK surface-directe : fin des mesures");
            log.append("\nLECTURA_COMPLETE");
            runOnMainSync(a::finish);
        } catch (Throwable e) {
            code = Activity.RESULT_CANCELED;
            log.append("\nLECTURA_ERROR surface-directe : ").append(HoloCostChecks.oneLine(e));
        } finally {
            if (drainer != null) drainer.finish();
            if (codec != null) {
                try { codec.signalEndOfInputStream(); } catch (Exception ignored) { }
                try { if (drainer != null) drainer.join(20000); } catch (InterruptedException ignored) { }
                try { codec.stop(); } catch (Exception ignored) { }
                codec.release();
            }
            if (surface != null) surface.release();
        }
        out.putString("stream", log + "\n");
        finish(code, out);
    }

    /** Scène : fond, terminal à gauche (60 lignes), hologramme à droite (dessin à chaque image). */
    private static void scene(Canvas c, HoloView view) {
        c.drawColor(Color.rgb(16, 32, 48));
        Paint text = new Paint(Paint.ANTI_ALIAS_FLAG);
        text.setTypeface(android.graphics.Typeface.MONOSPACE);
        text.setTextSize(20);
        text.setColor(Color.rgb(200, 230, 200));
        for (int line = 0; line < 60; line++) {
            c.drawText("[  ok  ] cœur " + line + " tension 1.2 V · cache L3 " + (line * 37 % 100) + "%", 16, 24 + line * 20, text);
        }
        c.save();
        c.translate(W / 2f, 0);
        view.draw(c);
        c.restore();
    }

    private static double median(double[] values) {
        return percentile(values, 0.5);
    }

    private static double percentile(double[] values, double p) {
        double[] v = Arrays.copyOf(values, values.length);
        Arrays.sort(v);
        return v[Math.min(v.length - 1, (int) Math.floor(p * v.length))];
    }

    /** Vide la sortie de l’encodeur jusqu’à la fin du flux, pour que la surface d’entrée ne se bloque pas. */
    private static final class Drainer extends Thread {
        private final MediaCodec codec;

        Drainer(MediaCodec codec) { this.codec = codec; }

        /** Le flux se termine par signalEndOfInputStream : la boucle s’arrête au drapeau de fin, ou à une erreur. */
        void finish() { }

        @Override public void run() {
            MediaCodec.BufferInfo info = new MediaCodec.BufferInfo();
            while (true) {
                try {
                    int index = codec.dequeueOutputBuffer(info, 10000);
                    if (index >= 0) codec.releaseOutputBuffer(index, false);
                    if ((info.flags & MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0) break;
                } catch (Exception e) {
                    break;
                }
            }
        }
    }
}
