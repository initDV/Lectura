package io.github.initdv.lectura;

import android.content.res.ColorStateList;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.PorterDuff;
import android.graphics.PorterDuffXfermode;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.ScrollView;
import android.widget.SeekBar;
import android.widget.TextView;
import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Atlas HOLO en panneau latéral : une ligne par domaine (icône, nom, nombre, action), un catalogue par domaine
 * avec miniatures, une recherche en haut. Les appels réseau et disque passent par la file de l’application ;
 * l’affichage reste sur le fil principal. Les miniatures ne sont téléchargées qu’à l’ouverture d’un catalogue.
 */
final class HoloAtlasPanel {
    private static final int SHADE = 0x8c06060a;

    private final MainActivity a;
    private final Ui u;
    private final HoloAtlas atlas;
    /** Icônes SVG des domaines, lues une fois et gardées pour la session. */
    private final Map<String, Svg> icons = new HashMap<>();
    private FrameLayout overlay;
    private LinearLayout panel, indicator, list, footer;
    private List<HoloAtlas.Pack> packs = new ArrayList<>();
    /** Résultat de la dernière recherche de mises à jour (vide tant que rien n’a été cherché, ou en cas d’erreur). */
    private String checkResult = "";
    private List<HoloAtlas.Hologram> holograms = new ArrayList<>();
    private Map<String, Bitmap> thumbs = new HashMap<>();
    /** Domaine dont le catalogue est ouvert ; null : liste des domaines. */
    private HoloAtlas.Pack openPack;
    private String query = "", notice = "", busySlug = "";
    private long busyDone, busyTotal;
    private boolean loading, catalogLoading, catalogFailed;
    /** Ce qui est affiché dans la liste (titres) et comment : pour le contrôle de bout en bout. */
    private final List<String> shownTitles = new ArrayList<>();
    private int shownSymbols, shownPictures, shownPlaceholders;

    HoloAtlasPanel(MainActivity a, Ui u) {
        this.a = a;
        this.u = u;
        this.atlas = new HoloAtlas(a.getFilesDir());
    }

    private String t(String key, Object... data) { return a.t(key, data); }

    private interface Change { void apply(int value, boolean commit); }

    /** Ouvre le panneau à droite. Quand l’Atlas est activé, la liste se met à jour à chaque ouverture. */
    void open() {
        openPack = null;
        query = "";
        notice = "";
        loading = false;
        catalogLoading = false;
        catalogFailed = false;
        busySlug = "";
        packs = atlas.enabled() ? atlas.cachedIndex() : new ArrayList<>();
        overlay = a.showModal(SHADE, true);
        overlay.setPadding(0, 0, 0, 0);
        a.dimmedScene = true;
        int width = Math.min(u.d(360), (int) (a.getResources().getDisplayMetrics().widthPixels * 0.92f));
        panel = u.col();
        panel.setBackground(u.shape(u.surface, 18, u.border, 1));
        panel.setClickable(true);
        FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(width, ViewGroup.LayoutParams.MATCH_PARENT,
            Gravity.RIGHT | Gravity.TOP);
        lp.setMargins(0, u.d(8), u.d(8), u.d(8));
        overlay.addView(panel, lp);
        render();
        if (!a.reduced()) {
            panel.setTranslationX(width);
            panel.animate().translationX(0).setDuration(200).start();
        }
        if (atlas.enabled()) refresh();
    }

    /** Le panneau est encore affiché (ni fermé, ni remplacé). */
    private boolean alive() { return overlay != null && overlay.getParent() != null; }

    /** Reconstruit tout le panneau : en-tête, recherche, indicateur, liste, réglages. */
    private void render() {
        if (!alive()) return;
        panel.removeAllViews();
        LinearLayout top = u.row();
        u.pad(top, 16, 12);
        if (openPack != null) {
            TextView back = u.button(t("holo.atlas.back"), null, false, true, this::closeCatalog);
            top.addView(back, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.WRAP_CONTENT));
            u.gap(top, 10);
        }
        u.grow(top, u.heading(openPack != null ? openPack.title : t("holo.atlas.title"), 2));
        u.gap(top, 8);
        top.addView(u.iconButton("x", t("commun.fermer"), u.mutedText, 20, () -> a.dismiss()), u.lp(44, 44));
        panel.addView(top, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.WRAP_CONTENT));

        LinearLayout content = u.col();
        u.pad(content, 16, 0);
        panel.addView(content, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.WRAP_CONTENT));
        if (atlas.enabled()) {
            EditText search = u.field(query, t("holo.atlas.search"), false, 80, text -> {
                query = text;
                renderList();
            });
            u.add(content, search, 0);
            if (openPack == null) {
                u.add(content, u.button(t("holo.atlas.check"), "sparkle", false, true, () -> {
                    checkResult = "";
                    refresh();
                }), 8);
            }
            indicator = u.col();
            u.add(content, indicator, 8);
        } else {
            indicator = null;
        }

        ScrollView scroll = u.scroll();
        LinearLayout body = u.col();
        body.setPadding(u.d(16), 0, u.d(16), u.d(16));
        list = u.col();
        u.add(body, list, 8);
        footer = u.col();
        u.add(body, footer, 0);
        scroll.addView(body, new ScrollView.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.WRAP_CONTENT));
        panel.addView(scroll, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1));
        renderIndicator();
        renderList();
        renderFooter();
    }

    /** Indicateur de recherche : disparaît dès que l’index ou le catalogue est lu ; sinon erreur et « Réessayer ». */
    private void renderIndicator() {
        if (indicator == null) return;
        indicator.removeAllViews();
        if (openPack != null) {
            if (catalogLoading) {
                addSpinner(t("holo.atlas.catalog.loading"));
            } else if (catalogFailed) {
                showNotice(t("holo.atlas.catalog.error"), () -> loadCatalog(openPack));
            }
            return;
        }
        if (loading) addSpinner(t("holo.atlas.loading"));
        else if (!notice.isEmpty()) showNotice(notice, this::refresh);
        else if (!checkResult.isEmpty()) u.add(indicator, u.small(checkResult), 0);
    }

    private void addSpinner(String text) {
        LinearLayout row = u.row();
        ProgressBar spinner = new ProgressBar(a);
        spinner.setIndeterminateTintList(ColorStateList.valueOf(u.accent));
        row.addView(spinner, u.lp(20, 20));
        u.gap(row, 10);
        row.addView(u.small(text));
        indicator.addView(row, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.WRAP_CONTENT));
    }

    private void showNotice(String text, Runnable retry) {
        u.add(indicator, u.small(text), 0);
        u.add(indicator, u.button(t("holo.atlas.retry"), null, false, true, retry), 8);
    }

    /** Liste des domaines, ou hologrammes du domaine ouvert. */
    private void renderList() {
        if (list == null) return;
        list.removeAllViews();
        shownTitles.clear();
        shownSymbols = 0;
        shownPictures = 0;
        shownPlaceholders = 0;
        if (openPack != null) {
            renderHolograms();
            return;
        }
        if (!atlas.enabled()) {
            u.add(list, u.button(t("holo.atlas.activate"), "sparkle", true, false, this::activate), 8);
            return;
        }
        String needle = HoloAtlas.fold(query);
        for (HoloAtlas.Pack pack : packs) {
            if (!needle.isEmpty() && !HoloAtlas.fold(pack.title).contains(needle)
                && !HoloAtlas.fold(pack.domainId).contains(needle)) continue;
            renderRow(pack);
        }
        if (packs.isEmpty() && !loading && notice.isEmpty()) u.add(list, u.small(t("holo.atlas.empty")), 8);
    }

    private void renderRow(HoloAtlas.Pack pack) {
        HoloAtlas.State state = atlas.state(pack);
        String status;
        if (state == HoloAtlas.State.NOT_INSTALLED) status = t("holo.atlas.state.none");
        else if (state == HoloAtlas.State.INSTALLED) status = t("holo.atlas.state.installed", "v", atlas.installedVersion(pack));
        else status = t("holo.atlas.state.update", "v", pack.version);

        LinearLayout row = u.row();
        row.setBackground(u.touch(u.surface, 14, u.border, 1));
        u.pad(row, 12, 12);
        Svg symbol = icons.get(pack.slug);
        View glyph = symbol != null ? new Glyph(a, symbol, u.accent) : u.icon("sparkle", 24, u.accent);
        row.addView(glyph, u.lp(36, 36));
        u.gap(row, 12);

        LinearLayout text = u.col();
        text.addView(u.heading(pack.title, 3));
        text.addView(u.small(t("holo.atlas.count", "n", pack.count) + " · " + status));
        u.grow(row, text);

        LinearLayout actions = u.col();
        if (pack.slug.equals(busySlug)) {
            long percent = busyTotal > 0 ? busyDone * 100 / busyTotal : 0;
            actions.addView(u.small(t("holo.atlas.progress", "p", percent)));
        } else if (state == HoloAtlas.State.NOT_INSTALLED) {
            actions.addView(u.button(t("holo.atlas.download"), "download", true, false, () -> download(pack)));
        } else {
            if (state == HoloAtlas.State.UPDATE) {
                actions.addView(u.button(t("holo.atlas.update"), "download", true, false, () -> download(pack)));
                u.add(actions, u.button(t("holo.atlas.delete"), null, false, true, () -> remove(pack)), 6);
            } else {
                actions.addView(u.button(t("holo.atlas.delete"), null, false, true, () -> remove(pack)));
            }
        }
        row.addView(actions, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT,
            ViewGroup.LayoutParams.WRAP_CONTENT));
        u.click(row, () -> openCatalog(pack));
        u.add(list, row, 8);
        shownTitles.add(pack.title);
        if (symbol != null) shownSymbols++;
    }

    private void renderHolograms() {
        if (catalogLoading || catalogFailed) return;
        for (HoloAtlas.Hologram hologram : HoloAtlas.filter(holograms, query)) renderHologram(hologram);
    }

    private void renderHologram(HoloAtlas.Hologram hologram) {
        LinearLayout row = u.row();
        row.setBackground(u.shape(u.surface, 14, u.border, 1));
        u.pad(row, 10, 8);
        Bitmap picture = thumbs.get(hologram.id);
        if (picture != null) {
            ImageView thumb = new ImageView(a);
            thumb.setScaleType(ImageView.ScaleType.FIT_CENTER);
            thumb.setBackground(u.shape(u.surface2, 8, 0, 0));
            thumb.setImageBitmap(picture);
            row.addView(thumb, u.lp(64, 48));
            shownPictures++;
        } else {
            // Miniature absente ou non conforme : image de remplacement avec le symbole du domaine.
            LinearLayout box = u.col();
            box.setGravity(Gravity.CENTER);
            box.setBackground(u.shape(u.surface2, 8, 0, 0));
            Svg symbol = openPack == null ? null : icons.get(openPack.slug);
            View mark = symbol != null ? new Glyph(a, symbol, u.muted) : u.icon("sparkle", 20, u.muted);
            box.addView(mark, u.lp(24, 24));
            row.addView(box, u.lp(64, 48));
            shownPlaceholders++;
        }
        TextView title = u.heading(hologram.title, 3);
        title.setPadding(u.d(12), 0, 0, 0);
        u.grow(row, title);
        u.add(list, row, 8);
        shownTitles.add(hologram.title);
    }

    /** Réglages : délai de réapparition, placement de l’hologramme, désactivation. */
    private void renderFooter() {
        if (footer == null) return;
        footer.removeAllViews();
        if (!atlas.enabled() || openPack != null) return;
        LinearLayout delays = u.row();
        for (int seconds : new int[] {10, 20, 40}) {
            TextView choice = u.button(seconds + " s", null, seconds * 1000L == a.holoDelayMs(), false, () -> setDelay(seconds));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1);
            lp.rightMargin = u.d(6);
            delays.addView(choice, lp);
        }
        u.add(footer, delays, 8);
        placement();
    }

    /** Taille et position de l’hologramme : appliquées en direct, conservées entre les sessions. */
    private void placement() {
        if (a.stage == null) return;
        u.add(footer, u.heading(t("holo.place.title"), 3), 16);
        slider(t("holo.place.size"), 50, 200, (int) Math.round(a.stage.holoTaille()), (v, commit) ->
            a.stage.holoSet(v, a.stage.holoX(), a.stage.holoY(), commit));
        slider(t("holo.place.x"), -50, 50, (int) Math.round(a.stage.holoX()), (v, commit) ->
            a.stage.holoSet(a.stage.holoTaille(), v, a.stage.holoY(), commit));
        slider(t("holo.place.y"), -50, 50, (int) Math.round(a.stage.holoY()), (v, commit) ->
            a.stage.holoSet(a.stage.holoTaille(), a.stage.holoX(), v, commit));
        TextView reset = u.button(t("holo.place.reset"), null, false, true, () -> {
            a.stage.holoReset();
            renderFooter();
        });
        u.add(footer, reset, 8);
    }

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
        u.add(footer, row, 8);
    }

    private void setDelay(int seconds) {
        try {
            a.db.set("holoDelai", seconds);
        } catch (RuntimeException e) {
            notice = t("holo.atlas.error.storage");
            renderIndicator();
        }
        renderFooter();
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
        packs = new ArrayList<>();
        render();
        refresh();
    }

    /** Lit l’index sur le réseau ; hors ligne, garde la dernière liste connue et l’indique. */
    private void refresh() {
        if (loading || !alive() || !atlas.enabled()) return;
        loading = true;
        notice = "";
        checkResult = "";
        renderIndicator();
        renderList();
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
                if (!alive()) return;
                loading = false;
                packs = ready;
                notice = text;
                if (text.isEmpty()) checkResult = t("holo.atlas.checked", "n", ready.size());
                renderIndicator();
                renderList();
                loadIcons(ready);
            });
        });
    }

    /** Icônes des domaines : petits fichiers, vérifiés ; en cas d’échec, le symbole de l’application. */
    private void loadIcons(List<HoloAtlas.Pack> ready) {
        List<HoloAtlas.Pack> withIcon = new ArrayList<>();
        for (HoloAtlas.Pack pack : ready) if (pack.icon != null) withIcon.add(pack);
        if (withIcon.isEmpty()) return;
        a.queue.execute(() -> {
            Map<String, Svg> found = new HashMap<>();
            for (HoloAtlas.Pack pack : withIcon) {
                try (InputStream in = new FileInputStream(atlas.cached(pack, "icon", pack.icon, ".svg"))) {
                    found.put(pack.slug, new Svg(in));
                } catch (IOException | RuntimeException e) {
                    // Icône absente : la ligne garde le symbole de l’application.
                }
            }
            a.handler.post(() -> {
                if (!alive()) return;
                icons.putAll(found);
                renderList();
            });
        });
    }

    private void openCatalog(HoloAtlas.Pack pack) {
        openPack = pack;
        query = "";
        holograms = new ArrayList<>();
        thumbs = new HashMap<>();
        render();
        loadCatalog(pack);
    }

    private void closeCatalog() {
        openPack = null;
        query = "";
        catalogLoading = false;
        catalogFailed = false;
        render();
    }

    /** Catalogue du domaine (JSON) puis miniatures (ZIP), vérifiés par SHA-256 avant lecture. */
    private void loadCatalog(HoloAtlas.Pack pack) {
        catalogLoading = true;
        catalogFailed = false;
        renderIndicator();
        renderList();
        a.queue.execute(() -> {
            List<HoloAtlas.Hologram> items = new ArrayList<>();
            Map<String, Bitmap> pictures = new HashMap<>();
            boolean failed = false;
            try {
                if (pack.catalog == null || pack.miniatures == null) throw new IOException("Catalogue absent de l’index.");
                items = HoloAtlas.parseCatalog(HoloAtlas.readFile(atlas.cached(pack, "catalog", pack.catalog, ".json")),
                    pack.domainId);
            } catch (IOException | RuntimeException e) {
                failed = true;
            }
            if (!failed) {
                try {
                    pictures = decodeThumbnails(HoloAtlas.thumbnails(
                        atlas.cached(pack, "miniatures", pack.miniatures, ".zip"), items));
                } catch (IOException | RuntimeException e) {
                    // Miniatures indisponibles : le catalogue reste lisible avec les seuls titres.
                }
            }
            List<HoloAtlas.Hologram> ready = items;
            Map<String, Bitmap> pics = pictures;
            boolean bad = failed;
            a.handler.post(() -> {
                if (!alive() || openPack != pack) return;
                holograms = ready;
                thumbs = pics;
                catalogFailed = bad;
                catalogLoading = false;
                renderIndicator();
                renderList();
            });
        });
    }

    /** Décode les miniatures validées par {@link HoloAtlas#thumbnails} ; une miniature illisible est omise. */
    private static Map<String, Bitmap> decodeThumbnails(Map<String, byte[]> raw) {
        Map<String, Bitmap> out = new HashMap<>();
        for (Map.Entry<String, byte[]> entry : raw.entrySet()) {
            Bitmap picture = BitmapFactory.decodeByteArray(entry.getValue(), 0, entry.getValue().length);
            if (picture != null) out.put(entry.getKey(), picture);
        }
        return out;
    }

    /** Titres affichés dans la liste, dans l’ordre. Accès de test. */
    List<String> shownTitles() { return new ArrayList<>(shownTitles); }

    /** Nombre de lignes de domaine avec leur symbole, de miniatures réelles et d’images de remplacement. */
    int[] shownCounts() { return new int[] {shownSymbols, shownPictures, shownPlaceholders}; }

    /** Vrai pendant l’ouverture d’un catalogue ou la lecture de l’index. Accès de test. */
    boolean busy() { return loading || catalogLoading; }

    private void download(HoloAtlas.Pack pack) {
        busySlug = pack.slug;
        busyDone = 0;
        busyTotal = pack.size;
        notice = "";
        renderIndicator();
        renderList();
        a.queue.execute(() -> {
            String message = "";
            try {
                atlas.download(pack, (done, total) -> a.handler.post(() -> {
                    if (!alive() || !pack.slug.equals(busySlug)) return;
                    busyDone = done;
                    busyTotal = total;
                    renderList();
                }));
            } catch (IOException | RuntimeException e) {
                message = t("holo.atlas.error.download", "msg", String.valueOf(e.getMessage()));
            }
            String text = message;
            a.handler.post(() -> {
                if (!alive()) return;
                busySlug = "";
                notice = text;
                renderIndicator();
                renderList();
            });
        });
    }

    private void remove(HoloAtlas.Pack pack) {
        a.queue.execute(() -> {
            atlas.remove(pack);
            a.handler.post(() -> {
                if (alive()) renderList();
            });
        });
    }

    /** Symbole SVG de l’Atlas, dessiné dans la couleur de l’application ; la transparence du dessin est conservée. */
    static final class Glyph extends View {
        private final Svg svg;
        private final Paint tint = new Paint(Paint.ANTI_ALIAS_FLAG);

        Glyph(MainActivity a, Svg svg, int color) {
            super(a);
            this.svg = svg;
            tint.setColor(color);
            tint.setXfermode(new PorterDuffXfermode(PorterDuff.Mode.SRC_IN));
        }

        @Override protected void onDraw(Canvas c) {
            int w = getWidth(), h = getHeight();
            int layer = c.saveLayer(0, 0, w, h, null);
            svg.fit(c, 0, 0, w, h, false);
            c.drawRect(0, 0, w, h, tint);
            c.restoreToCount(layer);
        }
    }
}
