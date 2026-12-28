package io.github.initdv.lectura;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;
import org.json.JSONArray;
import org.json.JSONObject;

/**
 * Hologrammes des domaines installés, lus directement dans leurs ZIP (aucune extraction).
 * Seuls les domaines installés entrent dans le moteur de déclencheurs et dans l’affichage.
 */
final class HoloCatalog {
    private static final Pattern ID = Pattern.compile("[a-z0-9]+(?:-[a-z0-9]+)*");
    private static final int SVG_LIMIT = 256 * 1024;

    static final class Item {
        final String id, title;
        final File zip;
        final HoloTriggers.Entry entry;
        /** SVG déjà en mémoire (paquet Processeur) ; null pour un hologramme lu dans un ZIP d’Atlas. */
        final byte[] svg;

        Item(String id, String title, File zip, HoloTriggers.Entry entry) {
            this.id = id;
            this.title = title;
            this.zip = zip;
            this.entry = entry;
            this.svg = null;
        }

        Item(String id, String title, byte[] svg, HoloTriggers.Entry entry) {
            this.id = id;
            this.title = title;
            this.zip = null;
            this.entry = entry;
            this.svg = svg;
        }
    }

    /**
     * Catalogue construit par l’appelant (paquet Processeur : dessins déjà en mémoire, sans déclencheur). Ce fichier
     * ne dépend pas du paquet : il reste compilable seul dans les contrôles hôte.
     */
    static HoloCatalog depuisItems(List<Item> items) {
        return new HoloCatalog(new ArrayList<>(items));
    }

    private final List<Item> items;
    private final Map<String, Item> byId;

    private HoloCatalog(List<Item> items) {
        this.items = Collections.unmodifiableList(items);
        this.byId = new HashMap<>();
        for (Item i : items) byId.put(i.id, i);
    }

    /** Charge les hologrammes des domaines installés d’après l’index mis en cache. */
    static HoloCatalog load(HoloAtlas atlas, List<HoloAtlas.Pack> packs) {
        List<Item> out = new ArrayList<>();
        for (HoloAtlas.Pack pack : packs) {
            File zip = atlas.installedZip(pack);
            if (zip == null || !zip.isFile()) continue;
            try (ZipFile z = new ZipFile(zip)) {
                for (java.util.Enumeration<? extends ZipEntry> e = z.entries(); e.hasMoreElements(); ) {
                    String name = e.nextElement().getName();
                    if (!name.startsWith("holograms/") || !name.endsWith(".json")) continue;
                    String id = name.substring("holograms/".length(), name.length() - ".json".length());
                    if (!ID.matcher(id).matches() || z.getEntry("holograms/" + id + ".svg") == null) continue;
                    JSONObject o = new JSONObject(read(z.getInputStream(z.getEntry(name)), 64 * 1024));
                    if (!id.equals(o.optString("id"))) continue;
                    List<String> triggers = new ArrayList<>();
                    JSONArray t = o.optJSONArray("triggers");
                    for (int i = 0; t != null && i < t.length(); i++) triggers.add(t.optString(i));
                    String title = o.optString("title_fr", id);
                    out.add(new Item(id, title, zip, new HoloTriggers.Entry(id, title, triggers)));
                }
            } catch (Exception ignored) { // JSONException est vérifiée sur Android : catch générique
                // Un ZIP illisible n’est pas utilisé ; le reste de l’Atlas continue.
            }
        }
        // Un identifiant présent dans deux domaines n’est retenu qu’une fois.
        List<Item> unique = new ArrayList<>();
        java.util.Set<String> seen = new java.util.HashSet<>();
        for (Item i : out) if (seen.add(i.id)) unique.add(i);
        return new HoloCatalog(unique);
    }

    List<HoloTriggers.Entry> entries() {
        List<HoloTriggers.Entry> out = new ArrayList<>(items.size());
        for (Item i : items) out.add(i.entry);
        return out;
    }

    Item item(String id) { return byId.get(id); }

    int size() { return items.size(); }

    /** SVG d’un hologramme installé, lu dans son ZIP. Null si absent. */
    /** SVG lus dans les ZIP, gardés une fois lus : l’entrée d’un hologramme ne rouvre plus le ZIP. */
    private final Map<String, byte[]> zipSvg = new java.util.concurrent.ConcurrentHashMap<>();

    byte[] svg(String id) {
        Item item = byId.get(id);
        if (item == null) return null;
        if (item.svg != null) return item.svg;
        byte[] cached = zipSvg.get(id);
        if (cached != null) return cached;
        try (ZipFile z = new ZipFile(item.zip)) {
            ZipEntry entry = z.getEntry("holograms/" + id + ".svg");
            if (entry == null) return null;
            byte[] bytes = readBytes(z.getInputStream(entry), SVG_LIMIT);
            zipSvg.put(id, bytes);
            return bytes;
        } catch (IOException e) {
            return null;
        }
    }

    private static String read(InputStream in, int limit) throws IOException {
        return new String(readBytes(in, limit), "UTF-8");
    }

    private static byte[] readBytes(InputStream in, int limit) throws IOException {
        try (InputStream source = in) {
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            byte[] buffer = new byte[8192];
            for (int n; (n = source.read(buffer)) != -1; ) {
                out.write(buffer, 0, n);
                if (out.size() > limit) throw new IOException("Fichier trop volumineux dans le pack.");
            }
            return out.toByteArray();
        }
    }
}
