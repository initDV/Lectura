package io.github.initdv.lectura;

import android.app.AlertDialog;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.SeekBar;
import android.widget.TextView;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

/**
 * Fenêtre Hologrammes → Atlas : activation d’abord, puis liste des domaines avec leur état.
 * Les appels réseau et disque passent par la file de l’application ; l’affichage reste sur le fil principal.
 */
final class HoloAtlasPanel {
    private final MainActivity a;
    private final Ui u;
    private final HoloAtlas atlas;
    private AlertDialog dialog;
    private LinearLayout body;
    private List<HoloAtlas.Pack> packs = new ArrayList<>();
    private String notice = "", busySlug = "";
    private long busyDone, busyTotal;
    private boolean loading;

    HoloAtlasPanel(MainActivity a, Ui u) {
        this.a = a;
        this.u = u;
        this.atlas = new HoloAtlas(a.getFilesDir());
    }

    private String t(String key, Object... data) { return a.t(key, data); }

    /** Ouvre la fenêtre. Quand l’Atlas est activé, la liste se met à jour à chaque ouverture. */
    void open() {
        body = u.col();
        ScrollView scroll = u.scroll();
        scroll.addView(body);
        dialog = new AlertDialog.Builder(a).setView(scroll).setPositiveButton(t("holo.atlas.close"), null).create();
        dialog.show();
        if (atlas.enabled()) packs = atlas.cachedIndex();
        render();
        if (atlas.enabled()) refresh();
    }

    private void render() {
        if (body == null) return;
        body.removeAllViews();
        u.add(body, u.heading(t("holo.atlas.title"), 1), 0);
        if (!atlas.enabled()) {
            u.add(body, u.small(t("holo.atlas.explain")), 8);
            TextView activate = u.button(t("holo.atlas.activate"), "sparkle", true, false, this::activate);
            u.add(body, activate, 16);
        } else {
            if (loading) u.add(body, u.small(t("holo.atlas.loading")), 8);
            if (!notice.isEmpty()) u.add(body, u.small(notice), 8);
            if (packs.isEmpty() && !loading) u.add(body, u.small(t("holo.atlas.empty")), 8);
            for (HoloAtlas.Pack pack : packs) renderPack(pack);
            u.add(body, u.small(t("holo.atlas.delay", "s", a.holoDelayMs() / 1000)), 16);
            LinearLayout delays = u.row();
            for (int seconds : new int[] {10, 20, 40}) {
                TextView choice = u.button(seconds + " s", null, seconds * 1000L == a.holoDelayMs(), false, () -> setDelay(seconds));
                LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1);
                lp.rightMargin = u.d(6);
                delays.addView(choice, lp);
            }
            u.add(body, delays, 8);
            placement();
            TextView disable = u.button(t("holo.atlas.disable"), null, false, true, this::deactivate);
            u.add(body, disable, 16);
        }
        if (!atlas.enabled() && !notice.isEmpty()) u.add(body, u.small(notice), 8);
    }

    private void renderPack(HoloAtlas.Pack pack) {
        LinearLayout card = u.card();
        u.add(body, card, 12);
        card.addView(u.heading(pack.title, 2));
        card.addView(u.small(t("holo.atlas.count", "n", pack.count)));
        HoloAtlas.State state = atlas.state(pack);
        String installed = atlas.installedVersion(pack);
        String status;
        if (state == HoloAtlas.State.NOT_INSTALLED) status = t("holo.atlas.state.none");
        else if (state == HoloAtlas.State.INSTALLED) status = t("holo.atlas.state.installed", "v", installed);
        else status = t("holo.atlas.state.update", "v", pack.version);
        u.add(card, u.small(status), 4);
        if (pack.slug.equals(busySlug)) {
            long percent = busyTotal > 0 ? busyDone * 100 / busyTotal : 0;
            u.add(card, u.small(t("holo.atlas.progress", "p", percent)), 8);
            return;
        }
        if (state == HoloAtlas.State.NOT_INSTALLED) {
            u.add(card, u.button(t("holo.atlas.download"), "download", true, false, () -> download(pack)), 8);
        } else {
            if (state == HoloAtlas.State.UPDATE) u.add(card, u.button(t("holo.atlas.update"), "download", true, false, () -> download(pack)), 8);
            u.add(card, u.button(t("holo.atlas.delete"), null, false, true, () -> remove(pack)), 8);
        }
    }

    /** Taille et position de l’hologramme : appliquées en direct, conservées entre les sessions. */
    private void placement() {
        if (a.stage == null) return;
        u.add(body, u.heading(t("holo.place.title"), 3), 16);
        slider(t("holo.place.size"), 50, 200, (int) Math.round(a.stage.holoTaille()), (v, commit) ->
            a.stage.holoSet(v, a.stage.holoX(), a.stage.holoY(), commit));
        slider(t("holo.place.x"), -50, 50, (int) Math.round(a.stage.holoX()), (v, commit) ->
            a.stage.holoSet(a.stage.holoTaille(), v, a.stage.holoY(), commit));
        slider(t("holo.place.y"), -50, 50, (int) Math.round(a.stage.holoY()), (v, commit) ->
            a.stage.holoSet(a.stage.holoTaille(), a.stage.holoX(), v, commit));
        TextView reset = u.button(t("holo.place.reset"), null, false, true, () -> {
            a.stage.holoReset();
            render();
        });
        u.add(body, reset, 8);
    }

    private interface Change { void apply(int value, boolean commit); }

    private void slider(String label, int min, int max, int value, Change change) {
        LinearLayout row = u.col();
        row.addView(u.small(label));
        SeekBar bar = new SeekBar(a);
        bar.setMax(max - min);
        bar.setProgress(Math.max(0, Math.min(max - min, value - min)));
        bar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override public void onProgressChanged(SeekBar seek, int progress, boolean fromUser) {
                if (fromUser) change.apply(progress + min, false);
            }
            @Override public void onStartTrackingTouch(SeekBar seek) {}
            @Override public void onStopTrackingTouch(SeekBar seek) {
                change.apply(seek.getProgress() + min, true);
            }
        });
        row.addView(bar);
        u.add(body, row, 8);
    }

    private void setDelay(int seconds) {
        try {
            a.db.set("holoDelai", seconds);
        } catch (RuntimeException e) {
            notice = t("holo.atlas.error.storage");
        }
        render();
    }

    private void activate() {
        try {
            atlas.setEnabled(true);
        } catch (IOException e) {
            notice = t("holo.atlas.error.storage");
            render();
            return;
        }
        // Les hologrammes s’affichent dans la zone Atlas : l’activation l’ouvre si elle est fermée.
        if (a.stage != null && !a.stage.atlasMode) a.setAtlas(true);
        notice = "";
        render();
        refresh();
    }

    private void deactivate() {
        try {
            atlas.setEnabled(false);
        } catch (IOException e) {
            notice = t("holo.atlas.error.storage");
        }
        packs = new ArrayList<>();
        render();
    }

    /** Lit l’index sur le réseau ; hors ligne, affiche la dernière liste connue. */
    private void refresh() {
        if (loading) return;
        loading = true;
        notice = "";
        render();
        a.queue.execute(() -> {
            List<HoloAtlas.Pack> result;
            String message = "";
            try {
                result = atlas.fetchIndex();
            } catch (IOException | RuntimeException e) {
                result = atlas.cachedIndex();
                message = result.isEmpty() ? t("holo.atlas.error.index") : t("holo.atlas.error.offline");
            }
            List<HoloAtlas.Pack> ready = result;
            String text = message;
            a.handler.post(() -> {
                loading = false;
                packs = ready;
                notice = text;
                render();
            });
        });
    }

    private void download(HoloAtlas.Pack pack) {
        busySlug = pack.slug;
        busyDone = 0;
        busyTotal = pack.size;
        notice = "";
        render();
        a.queue.execute(() -> {
            String message = "";
            try {
                atlas.download(pack, (done, total) -> a.handler.post(() -> {
                    if (!pack.slug.equals(busySlug)) return;
                    busyDone = done;
                    busyTotal = total;
                    render();
                }));
            } catch (IOException | RuntimeException e) {
                message = t("holo.atlas.error.download", "msg", String.valueOf(e.getMessage()));
            }
            String text = message;
            a.handler.post(() -> {
                busySlug = "";
                notice = text;
                render();
            });
        });
    }

    private void remove(HoloAtlas.Pack pack) {
        a.queue.execute(() -> {
            atlas.remove(pack);
            a.handler.post(this::render);
        });
    }
}
