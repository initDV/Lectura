package io.github.initdv.lectura;

import android.app.Activity;
import android.app.Instrumentation;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.os.Bundle;
import java.io.InputStream;
import java.nio.ByteBuffer;
import java.security.MessageDigest;
import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;

/**
 * Preuve sur émulateur : les planches existantes (dessins de l’Atlas et personnages) sont rendues par le chemin
 * habituel de Svg. Chaque image est résumée par une empreinte SHA-256 (16 premiers caractères). Si la référence
 * tests/fixtures/svg-rendu-reference.txt est présente, chaque empreinte doit lui être identique : aucune planche
 * existante ne doit changer.
 */
public final class SvgRenderChecks extends Instrumentation {
    private static final int W = 960, H = 540;
    private static final String REFERENCE = "svg-rendu-reference.txt";

    @Override public void onCreate(Bundle args) { start(); }

    @Override public void onStart() {
        Bundle out = new Bundle();
        int code = Activity.RESULT_OK;
        StringBuilder log = new StringBuilder();
        try {
            Map<String, String> reference = readReference();
            int count = 0;
            StringBuilder changed = new StringBuilder();
            for (String dir : new String[] {"planches", "characters"}) {
                String[] names = getContext().getAssets().list(dir);
                Arrays.sort(names);
                for (String name : names) {
                    if (!name.endsWith(".svg")) continue;
                    String key = dir + "/" + name;
                    String hash = render(dir, name);
                    count++;
                    String expected = reference.get(key);
                    if (expected != null && !expected.equals(hash)) changed.append(' ').append(key);
                    log.append("\nLECTURA_OK svg-rendu ").append(key).append('=').append(hash);
                }
            }
            require(count > 0, "Aucune planche trouvée dans les ressources de test");
            if (reference.isEmpty()) {
                log.append("\nLECTURA_OK svg-rendu : référence absente, empreintes seulement (").append(count).append(" images)");
            } else {
                require(changed.length() == 0, "Planches modifiées :" + changed);
                log.append("\nLECTURA_OK svg-rendu : ").append(count).append(" planches identiques à la référence");
            }
            out.putString("stream", log + "\nLECTURA_COMPLETE\n");
        } catch (Throwable e) {
            code = Activity.RESULT_CANCELED;
            out.putString("stream", log + "\nLECTURA_ERROR svg-rendu : " + android.util.Log.getStackTraceString(e) + "\n");
        }
        finish(code, out);
    }

    private String render(String dir, String name) throws Exception {
        Svg svg;
        try (InputStream in = getContext().getAssets().open(dir + "/" + name)) {
            // Même chemin que l’application : planches de l’Atlas en mode diagramme, personnages sans.
            svg = dir.equals("planches") ? new Svg(in, true) : new Svg(in);
        }
        Bitmap bitmap = Bitmap.createBitmap(W, H, Bitmap.Config.ARGB_8888);
        svg.fit(new Canvas(bitmap), 0, 0, W, H, false);
        int[] pixels = new int[W * H];
        bitmap.getPixels(pixels, 0, W, 0, 0, W, H);
        ByteBuffer buffer = ByteBuffer.allocate(pixels.length * 4);
        buffer.asIntBuffer().put(pixels);
        byte[] digest = MessageDigest.getInstance("SHA-256").digest(buffer.array());
        StringBuilder hex = new StringBuilder();
        for (int i = 0; i < 8; i++) hex.append(String.format("%02x", digest[i] & 0xff));
        return hex.toString();
    }

    /** Référence « clé=empreinte » ; vide si le fichier n’est pas fourni à ce build. */
    private Map<String, String> readReference() throws Exception {
        Map<String, String> map = new HashMap<>();
        try (InputStream in = getContext().getAssets().open(REFERENCE)) {
            for (String line : new String(readAll(in), "UTF-8").split("\n")) {
                String[] parts = line.trim().split("=");
                if (parts.length == 2) map.put(parts[0], parts[1]);
            }
        } catch (java.io.IOException absent) {
            // Pas de référence : le contrôle n’affiche que les empreintes.
        }
        return map;
    }

    private static byte[] readAll(InputStream in) throws java.io.IOException {
        java.io.ByteArrayOutputStream bytes = new java.io.ByteArrayOutputStream();
        byte[] buf = new byte[8192];
        int n;
        while ((n = in.read(buf)) > 0) bytes.write(buf, 0, n);
        return bytes.toByteArray();
    }

    private static void require(boolean ok, String message) {
        if (!ok) throw new IllegalStateException(message);
    }
}
