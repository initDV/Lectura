package io.github.initdv.lectura;

import android.app.Activity;
import android.app.Instrumentation;
import android.app.UiAutomation;
import android.content.Intent;
import android.os.Bundle;
import android.os.ParcelFileDescriptor;
import android.os.SystemClock;
import android.util.Log;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.TextView;
import java.util.ArrayList;
import java.util.List;
import java.util.function.BooleanSupplier;
import java.util.function.Predicate;

/**
 * Fenêtre Atlas HOLO, de bout en bout, dans l’application réelle : ouverture du panneau, activation, lecture de
 * l’index (ligne du domaine avec son icône), catalogue avec miniatures, recherche « cache », puis réseau coupé :
 * le bouton « Réessayer » doit apparaître et la liste connue doit rester. Le réseau est rétabli à la fin.
 */
public final class AtlasPanelChecks extends Instrumentation {
    private static final long WAIT_MS = 120_000;
    private static final String DOMAIN = "Processeur";

    @Override public void onCreate(Bundle args) { start(); }

    @Override public void onStart() {
        Bundle out = new Bundle();
        int code = Activity.RESULT_OK;
        StringBuilder log = new StringBuilder();
        try {
            Activity activity = startActivitySync(new Intent(getTargetContext(), MainActivity.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
            waitForIdleSync();
            run((MainActivity) activity, log);
            log.append("\nLECTURA_COMPLETE");
        } catch (Throwable e) {
            code = Activity.RESULT_CANCELED;
            log.append("\nLECTURA_ERROR atlas-panneau : ").append(Log.getStackTraceString(e));
        } finally {
            try {
                restoreNetwork();
            } catch (Throwable e) {
                log.append("\nLECTURA_ERROR atlas-panneau : rétablissement du réseau : ").append(Log.getStackTraceString(e));
            }
        }
        out.putString("stream", log + "\n");
        finish(code, out);
    }

    private void run(MainActivity m, StringBuilder log) throws Exception {
        HoloAtlas atlas = new HoloAtlas(m.getFilesDir());
        restoreNetwork();
        runOnMainSync(() -> {
            m.db.set("tutorielVu", true);
            m.go("scene");
        });
        atlas.setEnabled(false);
        waitFor(() -> m.scene != null, 10_000);

        // 1. Ouverture du panneau depuis la scène.
        // Le bouton « Atlas HOLO… » est dans la page Holo du studio ; il appelle ScenePage.openHoloAtlas().
        runOnMainSync(() -> m.scene.openHoloAtlas());
        require(await(() -> m.modal != null && m.scene.holoAtlas != null, 10_000), "panneau non ouvert");
        log.append("\nLECTURA_OK atlas-panneau ouverture : panneau latéral affiché depuis la page Holo du studio");

        // 2. Activation de l’Atlas depuis le panneau.
        click(findText(m.modal, m.t("holo.atlas.activate")), "bouton « " + m.t("holo.atlas.activate") + " »");
        require(atlas.enabled(), "Atlas non activé");
        HoloAtlasPanel panel = m.scene.holoAtlas;

        // 3. Index lu : ligne du domaine avec son icône.
        require(await(() -> panel.shownTitles().contains(DOMAIN) && !panel.busy(), WAIT_MS),
            "index non lu ou domaine absent (titres : " + mainValue(() -> panel.shownTitles()) + ")");
        // Chaque domaine qui publie une icône dans l’index doit afficher la sienne (le nombre de domaines varie).
        int withIcon = 0;
        for (HoloAtlas.Pack p : atlas.cachedIndex()) if (p.icon != null) withIcon++;
        require(withIcon >= 1, "index sans icône de domaine");
        final int expectedIcons = withIcon;
        if (!await(() -> panel.shownCounts()[0] == expectedIcons, 30_000)) {
            require(false, "icône du domaine absente (attendu " + expectedIcons + ", affiché " + mainValue(() -> panel.shownCounts()[0]) + ") : " + iconDiagnosis(atlas));
        }
        int glyphs = count(m.modal, HoloAtlasPanel.Glyph.class, true);
        require(glyphs >= 1, "aucune icône SVG dessinée dans le panneau");
        log.append("\nLECTURA_OK atlas-panneau index : domaine « ").append(DOMAIN)
            .append(" » lu, ligne avec icône teintée dessinée (").append(glyphs).append(" symbole(s))");

        // 4. Catalogue du domaine avec miniatures.
        click(clickableAncestor(findText(m.modal, DOMAIN)), "ligne « " + DOMAIN + " »");
        require(await(() -> panel.shownTitles().size() == 100 && !panel.busy(), WAIT_MS),
            "catalogue non affiché (" + mainValue(() -> panel.shownTitles().size()) + " hologrammes)");
        int[] counts = mainValue(() -> panel.shownCounts());
        int drawn = countImages(m.modal);
        require(drawn >= 1 && counts[1] >= 1, "aucune miniature affichée");
        log.append("\nLECTURA_OK atlas-panneau catalogue : 100 hologrammes ; miniatures réelles ")
            .append(counts[1]).append(", images de remplacement ").append(counts[2])
            .append(", ImageView dessinées avec image ").append(drawn);

        // 5. Recherche « cache » : liste filtrée, titres attendus.
        HoloAtlas.Pack pack = null;
        for (HoloAtlas.Pack p : atlas.cachedIndex()) if ("001-processeur".equals(p.slug)) pack = p;
        require(pack != null, "index local sans le domaine");
        List<HoloAtlas.Hologram> all = HoloAtlas.parseCatalog(
            HoloAtlas.readFile(atlas.cached(pack, "catalog", pack.catalog, ".json")), pack.domainId);
        List<String> expected = new ArrayList<>();
        for (HoloAtlas.Hologram h : HoloAtlas.filter(all, "cache")) expected.add(h.title);
        type(findEdit(m.modal, m.t("holo.atlas.search")), "cache");
        require(await(() -> panel.shownTitles().equals(expected) && !expected.isEmpty(), 30_000),
            "recherche « cache » : " + mainValue(() -> panel.shownTitles().size()) + " titre(s), attendus " + expected.size());
        log.append("\nLECTURA_OK atlas-panneau recherche : « cache » → ").append(expected.size())
            .append(" hologrammes, liste filtrée et identique au catalogue");
        type(findEdit(m.modal, m.t("holo.atlas.search")), "");
        require(await(() -> panel.shownTitles().size() == 100, 30_000), "recherche effacée : liste non restaurée");

        // 6. Réseau coupé : « Réessayer » apparaît, la liste connue reste affichée.
        setNetwork(false);
        runOnMainSync(m::dismiss);
        SystemClock.sleep(2000);
        runOnMainSync(() -> m.scene.openHoloAtlas());
        require(await(() -> visibleText(m.modal, m.t("holo.atlas.retry")), WAIT_MS),
            "« " + m.t("holo.atlas.retry") + " » absent quand le réseau est coupé");
        require(panel.shownTitles().contains(DOMAIN), "liste connue effacée hors ligne");
        log.append("\nLECTURA_OK atlas-panneau hors ligne : « ").append(m.t("holo.atlas.retry"))
            .append(" » affiché, liste connue conservée (").append(panel.shownTitles().size()).append(" lignes)");
        runOnMainSync(m::dismiss);
    }

    /** Diagnostic de l’icône d’un domaine : index, téléchargement vérifié, lecture SVG (pour un échec explicite). */
    private String iconDiagnosis(HoloAtlas atlas) {
        StringBuilder s = new StringBuilder();
        java.util.List<HoloAtlas.Pack> packs = atlas.cachedIndex();
        if (packs.isEmpty()) return "index local vide";
        try {
            for (HoloAtlas.Pack p : packs) {
                if (p.icon == null) {
                    s.append(p.slug).append(" : aucune icône dans l’index ; ");
                    continue;
                }
                try {
                    java.io.File f = atlas.cached(p, "icon", p.icon, ".svg");
                    s.append(p.slug).append(" : fichier ").append(f.length()).append(" o ; ");
                    try (java.io.InputStream in = new java.io.FileInputStream(f)) {
                        new Svg(in);
                        s.append("SVG lu ; ");
                    } catch (Throwable e) {
                        s.append("SVG refusé : ").append(e).append(" ; ");
                    }
                } catch (Throwable e) {
                    s.append(p.slug).append(" : téléchargement refusé : ").append(e).append(" ; ");
                }
            }
        } catch (Throwable e) {
            s.append("index illisible : ").append(e);
        }
        return s.toString();
    }

    private void restoreNetwork() throws Exception {
        setNetwork(true);
    }

    /** Mêmes commandes que l’harnais (airplane-mode, Wi-Fi, données mobiles). */
    private void setNetwork(boolean on) throws Exception {
        shell("cmd connectivity airplane-mode " + (on ? "disable" : "enable"));
        shell("svc wifi " + (on ? "enable" : "disable"));
        shell("svc data " + (on ? "enable" : "disable"));
        SystemClock.sleep(2000);
    }

    private void shell(String command) throws Exception {
        UiAutomation ui = getUiAutomation();
        try (ParcelFileDescriptor.AutoCloseInputStream in = new ParcelFileDescriptor.AutoCloseInputStream(ui.executeShellCommand(command))) {
            byte[] buffer = new byte[256];
            while (in.read(buffer) >= 0) {
                // Lecture jusqu’à la fin de la commande.
            }
        }
    }

    private static void require(boolean ok, String message) {
        if (!ok) throw new AssertionError(message);
    }

    private interface MainValue<T> { T get(); }

    private <T> T mainValue(MainValue<T> value) {
        Object[] box = new Object[1];
        runOnMainSync(() -> box[0] = value.get());
        @SuppressWarnings("unchecked") T result = (T) box[0];
        return result;
    }

    private boolean mainBoolean(BooleanSupplier condition) {
        boolean[] box = new boolean[1];
        runOnMainSync(() -> box[0] = condition.getAsBoolean());
        return box[0];
    }

    private boolean await(BooleanSupplier condition, long timeoutMs) {
        long end = SystemClock.uptimeMillis() + timeoutMs;
        while (true) {
            if (mainBoolean(condition)) return true;
            if (SystemClock.uptimeMillis() > end) return false;
            SystemClock.sleep(250);
        }
    }

    private void waitFor(BooleanSupplier condition, long timeoutMs) {
        require(await(condition, timeoutMs), "délai dépassé");
    }

    private void click(View view, String label) {
        require(view != null, "contrôle absent : " + label);
        runOnMainSync(() -> view.performClick());
    }

    private void type(EditText field, String text) {
        require(field != null, "champ de recherche absent");
        runOnMainSync(() -> field.setText(text));
    }

    private static View findView(View root, Predicate<View> match) {
        if (root == null) return null;
        if (match.test(root)) return root;
        if (root instanceof ViewGroup) {
            ViewGroup group = (ViewGroup) root;
            for (int i = 0; i < group.getChildCount(); i++) {
                View found = findView(group.getChildAt(i), match);
                if (found != null) return found;
            }
        }
        return null;
    }

    private static TextView findText(View root, String text) {
        return (TextView) findView(root, v -> v instanceof TextView && text.equals(((TextView) v).getText().toString()));
    }

    private static EditText findEdit(View root, String hint) {
        return (EditText) findView(root, v -> v instanceof EditText && hint.equals(((EditText) v).getHint() == null ? null : ((EditText) v).getHint().toString()));
    }

    private static boolean visibleText(View root, String text) {
        TextView found = findText(root, text);
        return found != null && found.isShown();
    }

    private static View clickableAncestor(View view) {
        View current = view;
        while (current != null) {
            if (current.hasOnClickListeners()) return current;
            current = current.getParent() instanceof View ? (View) current.getParent() : null;
        }
        return null;
    }

    private static <T> int count(View root, Class<T> type, boolean laidOut) {
        int[] n = {0};
        findView(root, v -> {
            if (type.isInstance(v) && (!laidOut || (v.getWidth() > 0 && v.getHeight() > 0))) n[0]++;
            return false;
        });
        return n[0];
    }

    private static int countImages(View root) {
        int[] n = {0};
        findView(root, v -> {
            if (v instanceof ImageView && ((ImageView) v).getDrawable() != null && v.getWidth() > 0) n[0]++;
            return false;
        });
        return n[0];
    }
}
