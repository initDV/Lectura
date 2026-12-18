package io.github.initdv.lectura;

import android.app.Activity;
import android.app.Instrumentation;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Picture;
import android.graphics.Rect;
import android.graphics.RectF;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.widget.FrameLayout;
import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.io.FileInputStream;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Comparator;
import java.util.Enumeration;
import java.util.List;
import java.util.Locale;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;
import org.json.JSONObject;

/**
 * Coût de chacun des hologrammes du domaine processeur, sur le chemin d’export réel ({@link HoloExportCache}, N validé),
 * sur l’émulateur.
 *
 * Pour chaque hologramme (ZIP réel installé par l’application), TURNS passages successifs ; un passage = les cent
 * hologrammes dans l’ordre. Chaque mesure : rafraîchissement de l’hologramme par le cache (fil d’interface), enregistrement
 * du Picture (fil d’interface), rastérisation du Picture (fil de l’encodeur). Taille : zone de l’hologramme au 720p (640 × 720).
 * Médiane des passages 2 à 4 (le premier chauffe) ; écart entre passages = max − min des passages 2 à 4.
 *
 * Sorties : lignes LECTURA_CSV holo-svg (une par hologramme : contenu du SVG) et LECTURA_CSV holo-pass (une par mesure),
 * lues par android/tests/mesures.py ; lignes LECTURA_OK holo-cout pour le journal.
 *
 * Expérience 3 (rastérisation réduite) : rendu à la moitié de la taille, puis agrandi dans le Picture ; temps et écart
 * de pixels avec le rendu plein. Sortie : lignes LECTURA_OK holo-cout.
 */
public final class HoloCostChecks extends Instrumentation {
    private static final int W = 640, H = 720;
    private static final int TURNS = 4;
    private static final long LOAD_MS = 500;
    private static final String DOMAIN = "001-processeur";

    static final class Holo {
        final String id, title;
        final byte[] svg;
        // Un passage par tour : rafraîchissement du cache, enregistrement (fil d’interface), rastérisation (encodeur).
        final double[] refreshSamples = new double[TURNS], recordSamples = new double[TURNS], rasterSamples = new double[TURNS];
        Holo(String id, String title, byte[] svg) { this.id = id; this.title = title; this.svg = svg; }
        double refreshMs() { return median(refreshSamples, 1); }
        double recordMs() { return median(recordSamples, 1); }
        double rasterMs() { return median(rasterSamples, 1); }
        double totalMs() { return recordMs() + rasterMs(); }
    }

    @Override public void onCreate(Bundle args) { start(); }

    @Override public void onStart() {
        Bundle out = new Bundle();
        int code = Activity.RESULT_OK;
        StringBuilder log = new StringBuilder();
        String step = "pack";
        try {
            File zip = installedPack(getTargetContext());
            step = "lecture du ZIP";
            List<Holo> holos = readHolograms(zip);
            log.append("\nLECTURA_OK holo-cout : ").append(holos.size()).append(" hologrammes lus dans le ZIP installé (")
                .append(zip.getName()).append(", ").append(zip.length()).append(" octets)");
            for (Holo h : holos) status("LECTURA_CSV holo-svg," + csvText(h));
            step = "activité";
            Activity a = startActivitySync(new Intent(getTargetContext(), MainActivity.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
            waitForIdleSync();
            step = "vue hors écran";
            final HoloView[] holder = new HoloView[1];
            onMain(() -> { holder[0] = offscreenView(a, W, H); return null; });
            HoloView view = holder[0];
            // Chemin d’export réel : le cache de l’export (N validé), dans la vue hors écran de cette taille.
            final HoloExportCache cache = new HoloExportCache(view, W, H);
            for (Holo h : holos) {
                for (int pass = 0; pass < TURNS; pass++) {
                    step = "passage " + (pass + 1) + " " + h.id;
                    onMain(() -> { view.show(h.svg, false); return null; });
                    Thread.sleep(LOAD_MS);
                    double[] t = measureExportPath(cache);
                    h.refreshSamples[pass] = t[0];
                    h.recordSamples[pass] = t[1];
                    h.rasterSamples[pass] = t[2];
                    // Une ligne par mesure, dans le journal : un arrêt par délai garde les mesures déjà faites.
                    status("LECTURA_CSV holo-pass," + (pass + 1) + "," + h.id + "," + f3(t[0]) + "," + f3(t[1]) + "," + f3(t[2]));
                }
            }
            step = "tableau";
            List<Holo> sorted = new ArrayList<>(holos);
            Collections.sort(sorted, new Comparator<Holo>() {
                @Override public int compare(Holo x, Holo y) { return Double.compare(y.totalMs(), x.totalMs()); }
            });
            for (int i = 0; i < 10 && i < sorted.size(); i++) {
                log.append("\nLECTURA_OK holo-cout top ").append(i + 1).append(" : ").append(describe(sorted.get(i)));
            }
            // Les cent, du plus lourd au plus léger, en quatre lignes (id et temps par image).
            for (int c = 0; c * 25 < sorted.size(); c++) {
                StringBuilder row = new StringBuilder();
                for (int i = c * 25; i < Math.min(sorted.size(), c * 25 + 25); i++) {
                    if (row.length() > 0) row.append(" · ");
                    row.append(sorted.get(i).id).append(' ').append(f1(sorted.get(i).totalMs()));
                }
                log.append("\nLECTURA_OK holo-cout tous, rangs ").append(c * 25 + 1).append(" à ").append(Math.min(sorted.size(), c * 25 + 25))
                    .append(" (ms par image) : ").append(row);
            }
            double sum = 0;
            for (Holo h : holos) sum += h.totalMs();
            log.append("\nLECTURA_OK holo-cout moyenne sur ").append(holos.size()).append(" hologrammes : ").append(f1(sum / holos.size()))
                .append(" ms par image (dessin + rastérisation)");
            // Comparaison demandée : CPU-020 (lent) et CPU-062.
            for (String id : new String[] {"cpu-020", "cpu-062"}) {
                Holo h = find(holos, id);
                if (h != null) log.append("\nLECTURA_OK holo-cout comparaison ").append(describe(h));
            }
            // Expérience 3 : rendu à la moitié puis agrandi, pour le plus lourd, le plus léger et CPU-013.
            step = "rendu réduit";
            HoloView half = onMain(() -> offscreenView(a, W / 2, H / 2));
            for (String id : new String[] {sorted.get(0).id, sorted.get(sorted.size() - 1).id, "cpu-013"}) {
                Holo h = find(holos, id);
                if (h == null) continue;
                step = "rendu réduit " + id;
                log.append("\nLECTURA_OK holo-cout moitié ").append(h.id).append(" : ").append(halfExperiment(a, view, half, h));
            }
            log.append("\nLECTURA_OK holo-cout : fin des mesures");
            log.append("\nLECTURA_COMPLETE");
            runOnMainSync(a::finish);
        } catch (Throwable e) {
            code = Activity.RESULT_CANCELED;
            log.append("\nLECTURA_ERROR holo-cout (étape : ").append(step).append(") : ").append(oneLine(e));
        }
        out.putString("stream", log + "\n");
        finish(code, out);
    }

    /** Une ligne : classe, message et premier cadre de chaque exception de la chaîne (les annotations gardent une ligne). */
    static String oneLine(Throwable e) {
        StringBuilder s = new StringBuilder();
        for (Throwable t = e; t != null; t = t.getCause()) {
            s.append(t.getClass().getSimpleName()).append(": ").append(t.getMessage());
            StackTraceElement[] st = t.getStackTrace();
            if (st.length > 0) s.append(" @ ").append(st[0].getFileName()).append(':').append(st[0].getLineNumber());
            if (t.getCause() != null) s.append(" <- ");
        }
        return s.toString();
    }

    private static String f1(double v) {
        return String.format(Locale.ROOT, "%.1f", v);
    }

    private static String f3(double v) {
        return String.format(Locale.ROOT, "%.3f", v);
    }

    /** Une ligne CSV par hologramme : identifiant, titre, taille, et ce que contient le SVG (sans guillemets ni virgules). */
    private static String csvText(Holo h) {
        String svg = new String(h.svg, StandardCharsets.UTF_8);
        return h.id + "," + h.title.replaceAll("[,;\"\\n\\r]", " ") + "," + (h.svg.length / 1024) + ","
            + count(svg, "<filter") + "," + (count(svg, "feGaussianBlur") + count(svg, "feDropShadow")) + ","
            + (count(svg, "<linearGradient") + count(svg, "<radialGradient")) + "," + count(svg, "@keyframes") + ","
            + count(svg, "<animate") + "," + (count(svg, "<mask") + count(svg, "<clipPath")) + "," + count(svg, "<path") + ","
            + count(svg, "<text");
    }

    /** Dessin, rastérisation, total, et ce que contient le SVG : filtres de flou, dégradés, animations, masques. */
    private static String describe(Holo h) {
        String svg = new String(h.svg, StandardCharsets.UTF_8);
        return h.id + " (" + h.title + ") : dessin " + f1(h.recordMs()) + " ms + rastérisation " + f1(h.rasterMs()) + " ms = "
            + f1(h.totalMs()) + " ms · " + (h.svg.length / 1024) + " Ko · filtres " + count(svg, "<filter")
            + " · flou " + (count(svg, "feGaussianBlur") + count(svg, "feDropShadow")) + " · dégradés "
            + (count(svg, "<linearGradient") + count(svg, "<radialGradient")) + " · animations @keyframes " + count(svg, "@keyframes")
            + " / <animate " + count(svg, "<animate") + " · masques/découpes " + (count(svg, "<mask") + count(svg, "<clipPath"))
            + " · éléments " + count(svg, "<path") + " chemins, " + count(svg, "<text") + " textes";
    }

    private static int count(String s, String needle) {
        int n = 0;
        for (int i = s.indexOf(needle); i >= 0; i = s.indexOf(needle, i + needle.length())) n++;
        return n;
    }

    private void status(String line) {
        Bundle b = new Bundle();
        b.putString("stream", "\n" + line);
        sendStatus(0, b);
    }

    /** Hologramme dont l’identifiant commence par {@code prefix} (cpu-013 trouve cpu-013-…). */
    static Holo find(List<Holo> holos, String prefix) {
        for (Holo h : holos) if (h.id.equals(prefix) || h.id.startsWith(prefix + "-")) return h;
        return null;
    }

    /** Le ZIP du domaine installé par l’application (téléchargé et vérifié par HoloAtlas, comme pour l’utilisateur). */
    static File installedPack(android.content.Context context) throws Exception {
        HoloAtlas atlas = new HoloAtlas(context.getFilesDir());
        // Le réseau de l’émulateur revient après le basculement du mode avion : on réessaie l’index quelques fois.
        List<HoloAtlas.Pack> packs = null;
        IOException last = null;
        for (int attempt = 0; attempt < 12 && packs == null; attempt++) {
            try {
                packs = atlas.fetchIndex();
            } catch (IOException e) {
                last = e;
                Thread.sleep(10_000);
            }
        }
        if (packs == null) throw last;
        HoloAtlas.Pack pack = null;
        for (HoloAtlas.Pack p : packs) if (DOMAIN.equals(p.slug)) pack = p;
        if (pack == null) throw new IllegalStateException("domaine " + DOMAIN + " absent de l’index");
        if (atlas.installedZip(pack) == null || !atlas.installedZip(pack).isFile()) atlas.download(pack, (done, total) -> { });
        File zip = atlas.installedZip(pack);
        if (zip == null || !zip.isFile()) throw new IllegalStateException("ZIP installé introuvable");
        return zip;
    }

    static List<Holo> readHolograms(File zip) throws Exception {
        List<Holo> out = new ArrayList<>();
        try (ZipFile z = new ZipFile(zip)) {
            for (Enumeration<? extends ZipEntry> e = z.entries(); e.hasMoreElements(); ) {
                String name = e.nextElement().getName();
                if (!name.startsWith("holograms/") || !name.endsWith(".svg")) continue;
                String id = name.substring("holograms/".length(), name.length() - ".svg".length());
                String title = id;
                ZipEntry json = z.getEntry("holograms/" + id + ".json");
                if (json != null) {
                    try (InputStream in = z.getInputStream(json)) {
                        title = new JSONObject(new String(HoloAtlas.readAtMost(in, 64 * 1024), "UTF-8")).optString("title_fr", id);
                    }
                }
                try (InputStream in = z.getInputStream(z.getEntry(name))) {
                    out.add(new Holo(id, title, HoloAtlas.readAtMost(in, 512 * 1024)));
                }
            }
        }
        Collections.sort(out, new Comparator<Holo>() {
            @Override public int compare(Holo x, Holo y) { return x.id.compareTo(y.id); }
        });
        return out;
    }

    /** WebView hors écran, mise en page à la taille demandée : comme la vue de service de l’export. */
    static HoloView offscreenView(Activity a, int w, int h) {
        FrameLayout layer = new FrameLayout(a);
        HoloView v = new HoloView(a);
        FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(w, h, Gravity.LEFT | Gravity.TOP);
        lp.leftMargin = -w - 16;
        lp.topMargin = -h - 16;
        layer.addView(v, lp);
        a.addContentView(layer, new FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT));
        v.measure(View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY), View.MeasureSpec.makeMeasureSpec(h, View.MeasureSpec.EXACTLY));
        v.layout(-w - 16, -h - 16, -16, -16);
        return v;
    }

    /**
     * Un passage sur le chemin d’export : {rafraîchissement de l’hologramme par le cache, enregistrement du Picture,
     * rastérisation du Picture} en ms. Le rafraîchissement est forcé (invalidate) : c’est le coût d’une image rafraîchie.
     */
    private double[] measureExportPath(HoloExportCache cache) throws Exception {
        final double[] t = new double[3];
        final Picture[] pic = new Picture[1];
        onMain(() -> {
            cache.invalidate();
            Picture p = new Picture();
            Canvas c = p.beginRecording(W, H);
            long t0 = System.nanoTime();
            cache.draw(c, 0, 0, 1f, 1000.0 / 30);
            t[1] = (System.nanoTime() - t0) / 1e6;
            p.endRecording();
            t[0] = cache.lastRefreshMs();
            pic[0] = p;
            return null;
        });
        Bitmap b = Bitmap.createBitmap(W, H, Bitmap.Config.ARGB_8888);
        long t1 = System.nanoTime();
        new Canvas(b).drawPicture(pic[0]);
        t[2] = (System.nanoTime() - t1) / 1e6;
        b.recycle();
        return t;
    }

    /** Médiane de {@link #TURNS} tours : {dessin sur le fil d’interface, rastérisation du Picture} en ms (ancien chemin). */
    private double[] measure(HoloView view, int w, int h) throws Exception {
        double[] record = new double[TURNS], raster = new double[TURNS];
        for (int i = 0; i < TURNS; i++) {
            final Picture[] pic = new Picture[1];
            final long[] t = new long[1];
            onMain(() -> {
                Picture p = new Picture();
                long t0 = System.nanoTime();
                Canvas c = p.beginRecording(w, h);
                view.draw(c);
                p.endRecording();
                t[0] = System.nanoTime() - t0;
                pic[0] = p;
                return null;
            });
            record[i] = t[0] / 1e6;
            long t1 = System.nanoTime();
            Bitmap b = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
            new Canvas(b).drawPicture(pic[0]);
            raster[i] = (System.nanoTime() - t1) / 1e6;
            b.recycle();
        }
        return new double[] {median(record, 1), median(raster, 1)};
    }

    /**
     * Rendu à la moitié (WebView à w/2 × h/2), agrandi dans le Picture. Retourne les temps et l’écart de pixels
     * avec le rendu plein (écart moyen par canal sur 255, et part des pixels qui diffèrent de plus de 16).
     */
    private String halfExperiment(Activity a, HoloView full, HoloView half, Holo h) throws Exception {
        onMain(() -> { full.show(h.svg, false); return null; });
        Thread.sleep(LOAD_MS);
        double[] fullTimes = measure(full, W, H);
        int[] fullPixels = rasterPixels(full, W, H);
        onMain(() -> { half.show(h.svg, false); return null; });
        Thread.sleep(LOAD_MS);
        double[] halfRecord = new double[TURNS], halfRaster = new double[TURNS], upRaster = new double[TURNS];
        int[] upPixels = null;
        for (int i = 0; i < TURNS; i++) {
            final Bitmap[] small = new Bitmap[1];
            final long[] rec = new long[1];
            onMain(() -> {
                Bitmap b = Bitmap.createBitmap(W / 2, H / 2, Bitmap.Config.ARGB_8888);
                long t0 = System.nanoTime();
                half.draw(new Canvas(b));
                rec[0] = System.nanoTime() - t0;
                small[0] = b;
                return null;
            });
            halfRecord[i] = rec[0] / 1e6;
            // Agrandissement dans le Picture, comme l’enregistrement le ferait pour une image réduite.
            Picture pic = new Picture();
            Canvas c = pic.beginRecording(W, H);
            Paint paint = new Paint(Paint.FILTER_BITMAP_FLAG);
            c.drawBitmap(small[0], new Rect(0, 0, W / 2, H / 2), new RectF(0, 0, W, H), paint);
            pic.endRecording();
            long t1 = System.nanoTime();
            Bitmap up = Bitmap.createBitmap(W, H, Bitmap.Config.ARGB_8888);
            new Canvas(up).drawPicture(pic);
            upRaster[i] = (System.nanoTime() - t1) / 1e6;
            if (i == TURNS - 1) {
                upPixels = new int[W * H];
                up.getPixels(upPixels, 0, W, 0, 0, W, H);
            }
            up.recycle();
            small[0].recycle();
        }
        double diff = 0;
        int far = 0;
        for (int i = 0; i < fullPixels.length; i++) {
            int d = 0;
            for (int shift = 0; shift < 32; shift += 8) {
                int x = Math.abs(((fullPixels[i] >>> shift) & 0xff) - ((upPixels[i] >>> shift) & 0xff));
                d += x;
            }
            diff += d / 3.0;
            if (d / 3.0 > 16) far++;
        }
        diff /= fullPixels.length;
        return String.format(Locale.ROOT,
            "plein : dessin %.1f ms + rastérisation %.1f ms ; moitié : dessin %.1f ms + rastérisation %.1f ms + agrandissement %.1f ms ; "
                + "écart moyen %.2f / 255 par canal, pixels qui diffèrent de plus de 16 : %.1f %%",
            fullTimes[0], fullTimes[1], median(halfRecord, 1), median(halfRaster, 1), median(upRaster, 1), diff,
            100.0 * far / fullPixels.length);
    }

    private int[] rasterPixels(HoloView view, int w, int h) throws Exception {
        final Picture[] pic = new Picture[1];
        onMain(() -> {
            Picture p = new Picture();
            Canvas c = p.beginRecording(w, h);
            view.draw(c);
            p.endRecording();
            pic[0] = p;
            return null;
        });
        Bitmap b = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
        new Canvas(b).drawPicture(pic[0]);
        int[] pixels = new int[w * h];
        b.getPixels(pixels, 0, w, 0, 0, w, h);
        b.recycle();
        return pixels;
    }

    /** Médiane des valeurs, premier tour écarté quand {@code skip} vaut 1. */
    static double median(double[] values, int skip) {
        double[] v = Arrays.copyOfRange(values, skip, values.length);
        Arrays.sort(v);
        return v[v.length / 2];
    }

    private interface Work<T> { T run() throws Exception; }

    /** Exécute sur le fil d’interface et rend le résultat (les exceptions remontent). */
    private <T> T onMain(final Work<T> work) throws Exception {
        final Object[] result = new Object[1];
        final Exception[] error = new Exception[1];
        runOnMainSync(() -> {
            try {
                result[0] = work.run();
            } catch (Exception e) {
                error[0] = e;
            }
        });
        if (error[0] != null) throw error[0];
        @SuppressWarnings("unchecked") T value = (T) result[0];
        return value;
    }
}
