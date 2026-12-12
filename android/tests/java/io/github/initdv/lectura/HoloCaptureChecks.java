package io.github.initdv.lectura;

import android.app.Activity;
import android.app.Instrumentation;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Picture;
import android.graphics.Rect;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.Gravity;
import android.view.PixelCopy;
import android.view.View;
import android.widget.FrameLayout;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.util.Locale;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

/**
 * Expérience (aucun code livré) : quelles méthodes font entrer l’hologramme CPU-013, animé, dans un enregistrement
 * d’export ? Mesures dans les trois formats, sur l’émulateur. Pixels « fond » = pixels différents du fond uni.
 * E1 : View.draw sur un canevas logiciel. E2 : PixelCopy de la fenêtre. E3 : View.draw dans un Picture, puis rastérisé.
 * E4 : PixelCopy puis dessin dans un Picture, comme l’export.
 */
public final class HoloCaptureChecks extends Instrumentation {
    private static final int BG = 0xff102030;
    private static final String[] FORMAT = {"16:9", "9:16", "1:1"};
    // Zones de placement (pixels) : tiennent dans la fenêtre de l’émulateur 390 × 780.
    private static final int[][] ZONE = {{360, 202}, {200, 356}, {300, 300}};

    private interface Shot { Bitmap take() throws Exception; }
    // Sorties 1080p (les trois formats) ; l’hologramme occupe la moitié gauche de la sortie.
    private static final int[][] OUT = {{1920, 1080}, {1080, 1920}, {1080, 1080}};
    private byte[] svgBytes;

    @Override public void onCreate(Bundle args) { start(); }

    @Override public void onStart() {
        Bundle out = new Bundle();
        int code = Activity.RESULT_OK;
        StringBuilder log = new StringBuilder();
        try {
            byte[] svg = readAll(getContext().getAssets().open("holo-cpu-013.svg"));
            svgBytes = svg;
            Activity a = startActivitySync(new Intent(getTargetContext(), MainActivity.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
            waitForIdleSync();
            HoloView[] holder = new HoloView[1];
            runOnMainSync(() -> {
                FrameLayout root = new FrameLayout(a);
                root.setBackgroundColor(BG);
                holder[0] = new HoloView(a);
                root.addView(holder[0], new FrameLayout.LayoutParams(10, 10, Gravity.LEFT | Gravity.TOP));
                a.addContentView(root, new FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT));
            });
            waitForIdleSync();
            HoloView view = holder[0];
            runOnMainSync(() -> view.show(svg, false));
            Thread.sleep(1500);
            for (int f = 0; f < FORMAT.length; f++) {
                log.append("\nLECTURA_OK holo-capture netteté ").append(FORMAT[f]).append(" : ").append(sharpness(a, view, f));
            }
            log.append("\nLECTURA_OK holo-capture animation hors écran : ").append(animation(a, svg));
            log.append("\nLECTURA_OK holo-capture : fin des mesures");
            log.append("\nLECTURA_COMPLETE");
            runOnMainSync(a::finish);
        } catch (Throwable e) {
            code = Activity.RESULT_CANCELED;
            log.append("\nLECTURA_ERROR holo-capture : ").append(android.util.Log.getStackTraceString(e));
        }
        out.putString("stream", log + "\n");
        finish(code, out);
    }

    /** E9 : vue de service hors écran (comme dans l’export). Deux captures à 1 s d’écart : différentes si animée, identiques avec atlas-motion-off. */
    private String animation(Activity a, byte[] svg) {
        try {
            int animated = offscreenDiff(a, svg, false);
            int still = offscreenDiff(a, svg, true);
            return "pixels qui diffèrent à 1 s d’écart : " + animated + " animée, " + still + " avec atlas-motion-off";
        } catch (Throwable e) {
            return "erreur " + e.getClass().getSimpleName() + " " + e.getMessage();
        }
    }

    private int offscreenDiff(Activity a, byte[] svg, boolean reduce) throws Exception {
        final int W = 518, H = 324;
        final HoloView[] holder = new HoloView[1];
        onMain(() -> {
            FrameLayout layer = new FrameLayout(a);
            HoloView hv = new HoloView(a);
            FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(W, H, Gravity.LEFT | Gravity.TOP);
            lp.leftMargin = -W - 16;
            lp.topMargin = -H - 16;
            layer.addView(hv, lp);
            a.addContentView(layer, new FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT));
            hv.measure(View.MeasureSpec.makeMeasureSpec(W, View.MeasureSpec.EXACTLY), View.MeasureSpec.makeMeasureSpec(H, View.MeasureSpec.EXACTLY));
            hv.layout(-W - 16, -H - 16, -16, -16);
            hv.show(svg, reduce);
            holder[0] = hv;
            return null;
        });
        Thread.sleep(1500);
        int[] first = pixels(snapshot(holder[0], W, H));
        Thread.sleep(1000);
        int[] second = pixels(snapshot(holder[0], W, H));
        int diff = 0;
        for (int i = 0; i < first.length; i++) if (first[i] != second[i]) diff++;
        return diff;
    }

    private Bitmap snapshot(HoloView v, int w, int h) throws Exception {
        return onMain(() -> {
            Picture p = new Picture();
            Canvas rc = p.beginRecording(w, h);
            v.draw(rc);
            p.endRecording();
            return raster(p, w, h);
        });
    }

    private String format(Activity a, HoloView view, int f) throws Exception {
        float[] r = HoloPlacement.rect(0, 0, ZONE[f][0], ZONE[f][1], 100, 0, 0);
        final int x = Math.round(r[0]), y = Math.round(r[1]), w = Math.round(r[2]), h = Math.round(r[3]);
        runOnMainSync(() -> {
            FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(w, h, Gravity.LEFT | Gravity.TOP);
            lp.leftMargin = x;
            lp.topMargin = y;
            view.setLayoutParams(lp);
            view.requestLayout();
        });
        waitForIdleSync();
        Thread.sleep(1200);
        StringBuilder s = new StringBuilder("taille " + w + "x" + h + " ; ");
        s.append(measure("E1 View.draw", () -> onMain(() -> {
            Bitmap b = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
            b.eraseColor(BG);
            view.draw(new Canvas(b));
            return b;
        }))).append(" ; ");
        s.append(overlap(a, view, w, h)).append(" ; ");
        s.append(delayed(view, w, h)).append(" ; ");
        s.append(measure("E2 PixelCopy", () -> capture(a, view))).append(" ; ");
        s.append(measure("E3 View.draw dans Picture", () -> onMain(() -> {
            Picture p = new Picture();
            Canvas rc = p.beginRecording(w, h);
            view.draw(rc);
            p.endRecording();
            Bitmap b = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
            Canvas cb = new Canvas(b);
            cb.drawColor(BG);
            cb.drawPicture(p);
            return b;
        }))).append(" ; ");
        s.append(measure("E4 PixelCopy dans Picture", () -> {
            Bitmap cap = capture(a, view);
            Picture p = new Picture();
            Canvas rc = p.beginRecording(w, h);
            rc.drawBitmap(cap, 0, 0, null);
            p.endRecording();
            Bitmap b = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
            new Canvas(b).drawPicture(p);
            return b;
        }));
        return s.toString();
    }

    /** Netteté en sortie 1080p : E7 vue à la taille de l’écran mise à l’échelle, E8 vue de service à la taille de sortie. */
    private String sharpness(Activity a, HoloView view, int f) {
        int cw = OUT[f][0], ch = OUT[f][1];
        float[] r = HoloPlacement.rect(0, 0, cw / 2f, ch, 100, 0, 0);
        final int x = Math.round(r[0]), y = Math.round(r[1]), tw = Math.round(r[2]), th = Math.round(r[3]);
        StringBuilder s = new StringBuilder("sortie " + cw + "x" + ch + ", hologramme " + tw + "x" + th + " ; ");
        try {
            // Avant : la vue de test faisait 10×10 px, ce qui exagérait le flou. On part de la zone réelle de l’écran.
            final int[] screen = onMain(() -> {
                view.measure(View.MeasureSpec.makeMeasureSpec(ZONE[f][0], View.MeasureSpec.EXACTLY), View.MeasureSpec.makeMeasureSpec(ZONE[f][1], View.MeasureSpec.EXACTLY));
                view.layout(0, 0, ZONE[f][0], ZONE[f][1]);
                return new int[] {ZONE[f][0], ZONE[f][1]};
            });
            s.append(sharpMeasure("E7 mise à l’échelle (" + screen[0] + "x" + screen[1] + ")", () -> onMain(() -> {
                Picture p = new Picture();
                Canvas rc = p.beginRecording(cw, ch);
                rc.translate(x, y);
                rc.scale((float) tw / screen[0], (float) th / screen[1]);
                view.draw(rc);
                p.endRecording();
                return raster(p, cw, ch);
            }))).append(" ; ");
            final HoloView[] service = new HoloView[1];
            onMain(() -> {
                HoloView v = new HoloView(a);
                v.show(svgBytes, false);
                v.measure(View.MeasureSpec.makeMeasureSpec(tw, View.MeasureSpec.EXACTLY),
                    View.MeasureSpec.makeMeasureSpec(th, View.MeasureSpec.EXACTLY));
                v.layout(0, 0, tw, th);
                service[0] = v;
                return null;
            });
            Thread.sleep(2000);
            s.append(sharpMeasure("E8 vue de service (" + tw + "x" + th + ")", () -> onMain(() -> {
                Picture p = new Picture();
                Canvas rc = p.beginRecording(cw, ch);
                rc.translate(x, y);
                service[0].draw(rc);
                p.endRecording();
                return raster(p, cw, ch);
            })));
        } catch (Throwable e) {
            s.append("erreur ").append(e.getClass().getSimpleName()).append(' ').append(e.getMessage());
        }
        return s.toString();
    }

    /** Pixels d’hologramme et bords nets (paires de pixels voisins, tous deux hors fond, écart > 120), pour 1000 pixels. */
    private String sharpMeasure(String label, Shot shot) {
        try {
            Bitmap b = shot.take();
            int fond = nonBackground(b), edges = hardEdges(b);
            long t0 = System.nanoTime();
            for (int i = 0; i < 10; i++) shot.take();
            double ms = (System.nanoTime() - t0) / 1e6 / 10;
            return label + " : fond " + fond + " px, bords nets " + (fond == 0 ? 0 : 1000L * edges / fond)
                + " pour 1000 px, " + String.format(Locale.ROOT, "%.0f", ms) + " ms par image";
        } catch (Throwable e) {
            return label + " : erreur " + e.getClass().getSimpleName() + " " + e.getMessage();
        }
    }

    private static int hardEdges(Bitmap b) {
        int w = b.getWidth(), h = b.getHeight(), n = 0;
        int[] px = pixels(b);
        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                int p = px[y * w + x];
                if (p == BG) continue;
                if (x + 1 < w && px[y * w + x + 1] != BG && far(p, px[y * w + x + 1])) n++;
                if (y + 1 < h && px[(y + 1) * w + x] != BG && far(p, px[(y + 1) * w + x])) n++;
            }
        }
        return n;
    }

    private static boolean far(int p, int q) {
        return Math.abs(((p >> 16) & 255) - ((q >> 16) & 255)) + Math.abs(((p >> 8) & 255) - ((q >> 8) & 255))
            + Math.abs((p & 255) - (q & 255)) > 120;
    }

    /** Copie de la vue et capture de l’écran prises à la suite : pixels de l’hologramme communs aux deux (en %). */
    private String overlap(Activity a, HoloView view, int w, int h) {
        try {
            Bitmap copy = onMain(() -> {
                Bitmap b = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
                b.eraseColor(BG);
                view.draw(new Canvas(b));
                return b;
            });
            Bitmap shot = capture(a, view);
            int[] pa = pixels(copy), pb = pixels(shot);
            int inter = 0, union = 0;
            for (int i = 0; i < pa.length && i < pb.length; i++) {
                boolean ma = pa[i] != BG, mb = pb[i] != BG;
                if (ma && mb) inter++;
                if (ma || mb) union++;
            }
            return "E1/E2 chevauchement " + (union == 0 ? 0 : 100 * inter / union) + " %";
        } catch (Throwable e) {
            return "E1/E2 erreur " + e.getClass().getSimpleName() + " " + e.getMessage();
        }
    }

    /** Export : le Picture enregistré pendant l’image est rejoué plus tard sur un autre fil. */
    private String delayed(View view, int w, int h) {
        try {
            Picture p = onMain(() -> {
                Picture q = new Picture();
                Canvas rc = q.beginRecording(w, h);
                view.draw(rc);
                q.endRecording();
                return q;
            });
            Bitmap now = raster(p, w, h);
            Thread.sleep(400);
            Bitmap later = raster(p, w, h);
            int[] pa = pixels(now), pb = pixels(later);
            int same = 0;
            for (int i = 0; i < pa.length; i++) if (pa[i] == pb[i]) same++;
            return "E5 rejoué 400 ms plus tard : fond " + nonBackground(later) + " px (immédiat " + nonBackground(now)
                + " px), identiques " + (100 * same / pa.length) + " %";
        } catch (Throwable e) {
            return "E5 erreur " + e.getClass().getSimpleName() + " " + e.getMessage();
        }
    }

    private static Bitmap raster(Picture p, int w, int h) {
        Bitmap b = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(b);
        c.drawColor(BG);
        c.drawPicture(p);
        return b;
    }

    private static int[] pixels(Bitmap b) {
        int w = b.getWidth(), h = b.getHeight();
        int[] px = new int[w * h];
        b.getPixels(px, 0, w, 0, 0, w, h);
        return px;
    }

    /** Deux images à 1 s d’écart (mouvement), puis 30 images pour le débit. */
    private String measure(String label, Shot shot) {
        try {
            Bitmap first = shot.take();
            Thread.sleep(1000);
            Bitmap second = shot.take();
            int fond = nonBackground(first), moving = differing(first, second);
            long t0 = System.nanoTime();
            for (int i = 0; i < 30; i++) shot.take();
            double fps = 30 / ((System.nanoTime() - t0) / 1e9);
            return label + " : fond " + fond + " px, mouvement 1 s " + moving + " px, "
                + String.format(Locale.ROOT, "%.1f", fps) + " i/s";
        } catch (Throwable e) {
            return label + " : erreur " + e.getClass().getSimpleName() + " " + e.getMessage();
        }
    }

    private <T> T onMain(Callable<T> c) throws Exception {
        Object[] box = new Object[1];
        Exception[] error = new Exception[1];
        runOnMainSync(() -> {
            try { box[0] = c.call(); } catch (Exception e) { error[0] = e; }
        });
        if (error[0] != null) throw error[0];
        @SuppressWarnings("unchecked") T result = (T) box[0];
        return result;
    }

    private Bitmap capture(Activity a, View v) throws Exception {
        int[] location = new int[2];
        v.getLocationInWindow(location);
        Rect rect = new Rect(location[0], location[1], location[0] + v.getWidth(), location[1] + v.getHeight());
        Bitmap bitmap = Bitmap.createBitmap(rect.width(), rect.height(), Bitmap.Config.ARGB_8888);
        CountDownLatch done = new CountDownLatch(1);
        int[] result = {-1};
        PixelCopy.request(a.getWindow(), rect, bitmap, r -> { result[0] = r; done.countDown(); },
            new Handler(Looper.getMainLooper()));
        if (!done.await(5, TimeUnit.SECONDS) || result[0] != PixelCopy.SUCCESS) {
            throw new IllegalStateException("PixelCopy " + result[0]);
        }
        return bitmap;
    }

    private static int nonBackground(Bitmap b) {
        int w = b.getWidth(), h = b.getHeight();
        int[] px = new int[w * h];
        b.getPixels(px, 0, w, 0, 0, w, h);
        int n = 0;
        for (int p : px) if (p != BG) n++;
        return n;
    }

    private static int differing(Bitmap a, Bitmap b) {
        int w = a.getWidth(), h = a.getHeight();
        int[] pa = new int[w * h], pb = new int[w * h];
        a.getPixels(pa, 0, w, 0, 0, w, h);
        b.getPixels(pb, 0, w, 0, 0, w, h);
        int n = 0;
        for (int i = 0; i < pa.length; i++) if (pa[i] != pb[i]) n++;
        return n;
    }

    private static byte[] readAll(InputStream in) throws java.io.IOException {
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        byte[] buf = new byte[8192];
        int n;
        while ((n = in.read(buf)) > 0) bytes.write(buf, 0, n);
        in.close();
        return bytes.toByteArray();
    }
}
