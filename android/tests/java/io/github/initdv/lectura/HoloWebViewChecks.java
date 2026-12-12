package io.github.initdv.lectura;

import android.app.Activity;
import android.app.Instrumentation;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.Rect;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.PixelCopy;
import android.view.View;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

/**
 * Preuve sur émulateur : le SVG d’un vrai hologramme de l’Atlas, chargé dans la vraie WebView de l’application,
 * varie entre deux captures à 1 s d’écart ; il reste identique avec l’interrupteur atlas-motion-off ;
 * il est mis à l’échelle sans déformation (bandes magenta latérales intactes).
 */
public final class HoloWebViewChecks extends Instrumentation {
    @Override public void onCreate(Bundle args) { start(); }

    @Override public void onStart() {
        Bundle out = new Bundle();
        int code = Activity.RESULT_OK;
        try {
            byte[] svg = read(getContext().getAssets().open("holo-cpu-013.svg"));
            // L’instrumentation tourne dans le processus de l’application : l’hôte est MainActivity,
            // lancée comme dans les autres contrôles ; la sonde est posée par-dessus, en plein écran magenta.
            Activity a = startActivitySync(new Intent(getTargetContext(), MainActivity.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
            waitForIdleSync();
            HoloView[] holder = new HoloView[1];
            runOnMainSync(() -> {
                android.widget.FrameLayout root = new android.widget.FrameLayout(a);
                root.setBackgroundColor(android.graphics.Color.MAGENTA);
                holder[0] = new HoloView(a);
                root.addView(holder[0], new android.widget.FrameLayout.LayoutParams(480, 250, android.view.Gravity.CENTER));
                a.addContentView(root, new android.widget.FrameLayout.LayoutParams(
                    android.widget.FrameLayout.LayoutParams.MATCH_PARENT, android.widget.FrameLayout.LayoutParams.MATCH_PARENT));
            });
            waitForIdleSync();
            HoloView view = holder[0];
            // Les méthodes WebView ne s’appellent que sur le fil principal.
            boolean[] settings = new boolean[4];
            runOnMainSync(() -> {
                android.webkit.WebSettings s = view.getSettings();
                settings[0] = s.getJavaScriptEnabled();
                settings[1] = s.getBlockNetworkLoads();
                settings[2] = s.getAllowFileAccess() || s.getAllowContentAccess();
                settings[3] = s.getAllowUniversalAccessFromFileURLs();
            });
            require(!settings[0], "JavaScript actif dans la WebView de l’Atlas");
            require(settings[1], "Réseau non bloqué dans la WebView de l’Atlas");
            require(!settings[2], "Accès aux fichiers actif dans la WebView de l’Atlas");
            require(!settings[3], "Accès universel aux fichiers actif dans la WebView de l’Atlas");

            runOnMainSync(() -> view.show(svg, false));
            Thread.sleep(1200);
            Bitmap first = capture(a, view);
            Thread.sleep(1000);
            Bitmap second = capture(a, view);
            int moving = differing(first, second);
            require(moving > 0, "Aucune animation visible : deux captures à 1 s identiques");

            int[] bands = bandsOf(second);
            require(bands[0] == 0 && bands[1] == 0, "Déformation ou découpe : des pixels de l’SVG débordent dans les bandes latérales (" + bands[0] + " / " + bands[1] + ")");

            runOnMainSync(() -> view.show(svg, true));
            Thread.sleep(1200);
            Bitmap reduced1 = capture(a, view);
            Thread.sleep(1000);
            Bitmap reduced2 = capture(a, view);
            int still = differing(reduced1, reduced2);
            require(still == 0, "Réglage « réduire les animations » sans effet : " + still + " pixels changent");

            String scale = android.provider.Settings.Global.getString(getContext().getContentResolver(), "animator_duration_scale");
            out.putString("stream", "\nLECTURA_OK holo-webview : WebView sans JavaScript ni réseau ; SVG animé : "
                + moving + " pixels changent entre deux captures à 1 s ; avec atlas-motion-off : "
                + still + " pixel changé ; bandes latérales magenta intactes (proportions conservées) ; animator_duration_scale="
                + scale + "\nLECTURA_COMPLETE\n");
            runOnMainSync(a::finish);
        } catch (Throwable e) {
            code = Activity.RESULT_CANCELED;
            out.putString("stream", "\nLECTURA_ERROR holo-webview : " + android.util.Log.getStackTraceString(e) + "\n");
        }
        finish(code, out);
    }

    /** Capture la zone réelle à l’écran (PixelCopy), animations comprises. */
    private Bitmap capture(Activity a, View v) throws Exception {
        int[] location = new int[2];
        v.getLocationInWindow(location);
        Rect rect = new Rect(location[0], location[1], location[0] + v.getWidth(), location[1] + v.getHeight());
        Bitmap bitmap = Bitmap.createBitmap(rect.width(), rect.height(), Bitmap.Config.ARGB_8888);
        CountDownLatch done = new CountDownLatch(1);
        int[] result = {-1};
        PixelCopy.request(a.getWindow(), rect, bitmap, r -> { result[0] = r; done.countDown(); },
            new Handler(Looper.getMainLooper()));
        require(done.await(5, TimeUnit.SECONDS) && result[0] == PixelCopy.SUCCESS, "Capture PixelCopy échouée (" + result[0] + ")");
        return bitmap;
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

    /** Pixels non magenta dans les bandes latérales (zones que le SVG ne doit pas occuper en 480 × 250). */
    private static int[] bandsOf(Bitmap b) {
        int w = b.getWidth(), h = b.getHeight(), band = 30;
        int[] left = new int[band * h], right = new int[band * h];
        int[] nl = {0}, nr = {0};
        b.getPixels(left, 0, band, 0, 0, band, h);
        b.getPixels(right, 0, band, w - band, 0, band, h);
        for (int p : left) if (p != 0xFFFF00FF) nl[0]++;
        for (int p : right) if (p != 0xFFFF00FF) nr[0]++;
        return new int[] {nl[0], nr[0]};
    }

    private static byte[] read(InputStream in) throws Exception {
        try (InputStream source = in) {
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            byte[] buffer = new byte[8192];
            for (int n; (n = source.read(buffer)) != -1; ) out.write(buffer, 0, n);
            return out.toByteArray();
        }
    }

    private static void require(boolean ok, String message) {
        if (!ok) throw new AssertionError(message);
    }
}
