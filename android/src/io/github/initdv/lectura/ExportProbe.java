package io.github.initdv.lectura;

import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Picture;
import android.graphics.Typeface;
import android.os.Handler;
import android.os.Looper;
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
 * Test d’export de 10 secondes, sur l’appareil même (bouton du diagnostic).
 *
 * Une scène synthétique (terminal à gauche, hologramme à droite, 720p) est exportée à 30 puis à 60 i/s, avec le chemin
 * d’export actuel : {@link MediaExport.Recording}, et l’hologramme par {@link HoloExportCache} (N validé). Pour chaque
 * cadence : images encodées (cadence réelle), trous (images sautées), et temps par étape. Rien n’est enregistré :
 * le fichier de test est supprimé après chaque run. Le résultat reste affiché dans le diagnostic.
 */
final class ExportProbe {
    static final int SECONDS = 10;
    static final int W = 1280, H = 720;
    private static final long SWAP_MS = 2000;
    private static final String[] HOLOGRAMS = {
        "<svg xmlns=\"http://www.w3.org/2000/svg\" viewBox=\"0 0 640 720\"><defs>"
            + "<radialGradient id=\"g\" cx=\"50%\" cy=\"50%\" r=\"50%\"><stop offset=\"0\" stop-color=\"#7fe7ff\"/>"
            + "<stop offset=\"1\" stop-color=\"#0b1c2c\" stop-opacity=\"0\"/></radialGradient>"
            + "<filter id=\"b\"><feGaussianBlur stdDeviation=\"6\"/></filter></defs>"
            + "<circle cx=\"320\" cy=\"360\" r=\"260\" fill=\"url(#g)\"/>"
            + "<g filter=\"url(#b)\" fill=\"none\" stroke=\"#7fe7ff\" stroke-width=\"6\">"
            + "<circle cx=\"320\" cy=\"360\" r=\"180\"/><rect x=\"200\" y=\"240\" width=\"240\" height=\"240\"/></g></svg>",
        "<svg xmlns=\"http://www.w3.org/2000/svg\" viewBox=\"0 0 640 720\"><defs>"
            + "<linearGradient id=\"l\" x1=\"0\" y1=\"0\" x2=\"1\" y2=\"1\"><stop offset=\"0\" stop-color=\"#ffb347\"/>"
            + "<stop offset=\"1\" stop-color=\"#3a0d2e\"/></linearGradient>"
            + "<filter id=\"b\"><feGaussianBlur stdDeviation=\"4\"/></filter></defs>"
            + "<polygon points=\"320,120 560,600 80,600\" fill=\"url(#l)\" opacity=\"0.8\"/>"
            + "<g filter=\"url(#b)\" fill=\"none\" stroke=\"#ffd27f\" stroke-width=\"5\">"
            + "<polygon points=\"320,160 520,580 120,580\"/></g></svg>",
    };

    /** Un run : cadence visée et ce que l’encodeur a réellement produit. */
    private static final class Run {
        final int fps, encoded, skipped, taken;
        final String holo, timings, fluency;
        Run(int fps, int encoded, int skipped, int taken, String holo, String timings, String fluency) {
            this.fps = fps; this.encoded = encoded; this.skipped = skipped; this.taken = taken;
            this.holo = holo; this.timings = timings; this.fluency = fluency;
        }
    }

    private final MainActivity a;
    private final Handler handler;
    private final Runnable changed;
    private volatile boolean running;
    private volatile String report = "";

    /** {@code changed} : appelé dans un fil quelconque quand le texte du résultat change. */
    ExportProbe(MainActivity a, Runnable changed) {
        this.a = a;
        this.handler = new Handler(Looper.getMainLooper());
        this.changed = changed;
    }

    boolean running() { return running; }

    /** Texte affiché dans le diagnostic : vide avant le premier test, puis état et résultats. */
    String report() { return report; }

    /** Lance le test sur le fil d’interface ; refusé pendant un export ou un autre test. */
    void start() {
        if (running) return;
        if (a.exports.session() != null) {
            a.note(a.t("diag.probe.occupe"), "info");
            return;
        }
        running = true;
        report = a.t("diag.probe.en.cours");
        changed.run();
        Thread thread = new Thread(this::runAll, "lectura-test-export");
        thread.start();
    }

    private void runAll() {
        StringBuilder text = new StringBuilder(a.t("diag.probe.titre", "secondes", SECONDS)).append('\n');
        try {
            HoloView[] view = new HoloView[1];
            FrameLayout[] layer = new FrameLayout[1];
            onUi(() -> {
                layer[0] = new FrameLayout(a);
                view[0] = new HoloView(a);
                FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(W / 2, H, Gravity.LEFT | Gravity.TOP);
                lp.leftMargin = -W / 2 - 16;
                lp.topMargin = -H - 16;
                layer[0].addView(view[0], lp);
                a.addContentView(layer[0], new FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT));
                view[0].measure(View.MeasureSpec.makeMeasureSpec(W / 2, View.MeasureSpec.EXACTLY), View.MeasureSpec.makeMeasureSpec(H, View.MeasureSpec.EXACTLY));
                view[0].layout(-W / 2 - 16, -H - 16, -16, -16);
                view[0].show(HOLOGRAMS[0].getBytes(java.nio.charset.StandardCharsets.UTF_8), false);
            });
            try {
                Thread.sleep(900);
                for (int fps : new int[] {30, 60}) {
                    Run run = one(view[0], fps);
                    text.append(a.t("diag.probe.ligne", "fps", run.fps,
                        "reel", String.format(Locale.ROOT, "%.1f", run.encoded / (double) SECONDS),
                        "encodees", run.encoded, "trous", run.skipped, "prises", run.taken))
                        .append('\n').append("    ").append(run.holo).append('\n')
                        .append("    ").append(a.t("diag.probe.etapes")).append(" : ").append(run.timings).append('\n')
                        .append("    ").append(run.fluency).append('\n');
                    report = text.toString();
                    changed.run();
                }
            } finally {
                onUi(() -> {
                    if (layer[0].getParent() != null) ((android.view.ViewGroup) layer[0].getParent()).removeView(layer[0]);
                    view[0].stopLoading();
                });
            }
            text.append(a.t("diag.probe.fin"));
        } catch (Exception | OutOfMemoryError e) {
            text.append(a.t("diag.probe.echec", "detail", String.valueOf(e.getMessage())));
        } finally {
            running = false;
            report = text.toString();
            changed.run();
        }
    }

    /** Un export complet de {@link #SECONDS} secondes à {@code fps}, sur le fil d’interface pour la boucle de scène. */
    private Run one(HoloView view, int fps) throws Exception {
        File dir = new File(a.getCacheDir(), "test-export");
        dir.mkdirs();
        MediaExport.Recording r = new MediaExport.Recording(W, H, dir, null, fps);
        CountDownLatch started = new CountDownLatch(1);
        ExecutorService worker = Executors.newSingleThreadExecutor();
        File file = null;
        try {
            Future<File> task = worker.submit(() -> r.run("mp4", started::countDown));
            if (!started.await(20, TimeUnit.SECONDS)) throw new IllegalStateException("encodeur non démarré");
            HoloExportCache cache = new HoloExportCache(view, W / 2, H);
            double slotMs = 1000.0 / fps;
            long total = SECONDS * 1_000_000L;
            CountDownLatch finished = new CountDownLatch(1);
            long[] taken = {0};
            long[] t0 = {0};
            long[] nextSwap = {0};
            int[] swaps = {0};
            Runnable[] tick = new Runnable[1];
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
                    view.show(HOLOGRAMS[swaps[0] % HOLOGRAMS.length].getBytes(java.nio.charset.StandardCharsets.UTF_8), false);
                    nextSwap[0] = now + SWAP_MS * 1000;
                }
                if (r.submit(now, p -> record(p, view, cache, slotMs))) taken[0]++;
                handler.postDelayed(tick[0], 1);
            };
            onUi(() -> tick[0].run());
            if (!finished.await(SECONDS + 60, TimeUnit.SECONDS)) throw new IllegalStateException("export bloqué");
            file = task.get(180, TimeUnit.SECONDS);
            return new Run(fps, r.encodedFrames(), r.skippedFrames(), (int) taken[0], cache.summary(), r.timings(), r.fluency());
        } finally {
            worker.shutdownNow();
            if (file != null) file.delete();
        }
    }

    /** Scène synthétique : terminal à gauche (texte, 60 lignes), hologramme à droite par {@link HoloExportCache}. */
    private static void record(Picture p, HoloView view, HoloExportCache cache, double slotMs) {
        long t0 = System.nanoTime();
        Canvas c = p.beginRecording(W, H);
        c.drawColor(Color.rgb(16, 32, 48));
        Paint text = new Paint(Paint.ANTI_ALIAS_FLAG);
        text.setTypeface(Typeface.MONOSPACE);
        text.setTextSize(22);
        text.setColor(Color.rgb(200, 230, 200));
        for (int line = 0; line < 30; line++) {
            c.drawText("[  ok  ] cœur " + line + " tension 1.2 V · cache L3 " + (line * 37 % 100) + "%", 0, 0, text);
        }
        for (int line = 0; line < 30; line++) {
            c.drawText("LSU load/store ligne " + line + " " + (line * 13 % 97), 16, 30 + line * 24, text);
        }
        cache.draw(c, W / 2f, 0, 1f, slotMs);
        p.endRecording();
        cache.frameDone((System.nanoTime() - t0) / 1e6);
    }

    /** Exécute {@code work} sur le fil d’interface et attend la fin. */
    private void onUi(Runnable work) throws InterruptedException {
        CountDownLatch done = new CountDownLatch(1);
        handler.post(() -> {
            try {
                work.run();
            } finally {
                done.countDown();
            }
        });
        done.await(30, TimeUnit.SECONDS);
    }
}
