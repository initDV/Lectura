package io.github.initdv.lectura;

import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.net.Uri;
import android.widget.LinearLayout;
import android.widget.Switch;
import android.widget.TextView;
import java.io.BufferedReader;
import java.io.File;
import java.io.IOException;
import java.io.OutputStream;
import java.io.StringReader;
import java.nio.file.Files;
import org.json.JSONArray;
import org.json.JSONObject;

/**
 * Réglages « Cerveau » : état, téléchargement vérifié, activation, suppression, journal (liste, Copier, Exporter).
 * Éteint par défaut. Activer ne lance aucune analyse tant que le tokenizer et l’inférence ne sont pas livrés.
 */
final class CerveauPanel {
    /** Progression du téléchargement en cours (une seule à la fois). */
    private static volatile boolean busy;
    private static volatile String progress = "";
    private static volatile TextView progressView;

    private final MainActivity a;
    private final Ui u;
    private final LinearLayout root;
    private final Runnable refresh;
    private final Cerveau cerveau;
    private final CerveauJournal journal;

    CerveauPanel(MainActivity a, LinearLayout root, Runnable refresh) {
        this.a = a;
        this.u = a.ui;
        this.root = root;
        this.refresh = refresh;
        File base = new File(a.getFilesDir(), "cerveau");
        cerveau = new Cerveau(base);
        // Journal hors du dossier du modèle : « Supprimer » n’efface pas le journal.
        journal = new CerveauJournal(new File(a.getFilesDir(), "cerveau-journal"));
        render();
    }

    /** Texte de l’application s’il existe, sinon le français fourni (fr.json n’est pas dans le dépôt Android). */
    private String t(String key, String fallback) {
        String s = a.t(key);
        return s.equals(key) ? fallback : s;
    }

    private boolean switchOn() { return a.db.settings.optBoolean(Cerveau.SETTING, Cerveau.DEFAULT_ENABLED); }
    private boolean journalOn() { return a.db.settings.optBoolean(CerveauJournal.SETTING, CerveauJournal.DEFAULT_ENABLED); }

    private void render() {
        boolean installed = cerveau.installed();
        boolean partial = new File(cerveau.model().getPath() + ".part").isFile() || new File(cerveau.tokenizer().getPath() + ".part").isFile();

        u.add(root, u.small(t("cerveau.aide", "Éteint par défaut. Rien n’est envoyé ni analysé tant que tu ne l’actives pas. Le texte reste sur ce téléphone.")), 0);
        TextView state = u.p(stateText(installed, partial));
        u.add(root, state, 10);
        if (busy) {
            progressView = state;
            u.add(root, u.small(progress), 4);
        } else {
            progressView = null;
        }

        Switch sw = new Switch(a);
        u.style(sw, 15, u.text, 500);
        sw.setMinimumHeight(u.d(48));
        sw.setText(t("cerveau.activer", "Activer le Cerveau"));
        sw.setChecked(switchOn());
        sw.setEnabled(!busy);
        sw.setOnCheckedChangeListener((b, value) -> {
            if (value && !cerveau.installed()) {
                sw.setChecked(false);
                a.note(t("cerveau.activer.avant", "Télécharge d’abord le modèle et le tokenizer."), "warn");
                return;
            }
            String refus = value ? cerveau.tokenizerRefusal() : null;
            if (refus != null) {
                sw.setChecked(false);
                a.note(t("cerveau.activer.refus", "Activation refusée : le tokenizer ne passe pas l’autocontrôle (") + refus + ").", "warn");
                log("activation", "refusee");
                return;
            }
            a.db.set(Cerveau.SETTING, value);
            if (value) a.note(t("cerveau.activer.sansMoteur", "Activé. Aucune analyse n’est encore branchée : les placements sont inchangés."), "info");
            log("activation", value ? "allume" : "eteint");
            refresh.run();
        });
        u.add(root, sw, 10);

        if (!installed && !busy) {
            String size = t("cerveau.taille", "113 Mo de modèle et 17 Mo de tokenizer");
            u.add(root, u.button(partial ? t("cerveau.reprendre", "Reprendre le téléchargement") : t("cerveau.telecharger", "Télécharger le Cerveau"),
                "download", true, false, () -> a.confirm(size + ". Le Wi‑Fi est conseillé. Les fichiers sont vérifiés (SHA-256) avant installation.", this::download)), 8);
        }
        if (installed || partial) {
            u.add(root, u.button(t("cerveau.supprimer", "Supprimer le Cerveau"), "trash", () -> a.confirm(
                t("cerveau.supprimer.confirmer", "Supprimer le modèle, le tokenizer et les téléchargements partiels ? Le journal est conservé."), this::remove)), 6);
        }
        u.add(root, u.button(t("cerveau.journal", "Journal du Cerveau…"), "chevron", this::journalWindow), 8);

        Switch journalSwitch = new Switch(a);
        u.style(journalSwitch, 15, u.text, 500);
        journalSwitch.setMinimumHeight(u.d(48));
        journalSwitch.setText(t("cerveau.journal.activer", "Garder un journal local"));
        journalSwitch.setChecked(journalOn());
        journalSwitch.setOnCheckedChangeListener((b, value) -> a.db.set(CerveauJournal.SETTING, value));
        u.add(root, journalSwitch, 10);
        u.add(root, u.small(CerveauJournal.WARNING), 2);
        u.add(root, u.small(t("cerveau.attribution",
            "Modèle : multilingual-e5-small (intfloat), licence MIT. Le texte de la licence et la révision sont affichés dans « À propos » avant toute activation.")), 10);
    }

    private String stateText(boolean installed, boolean partial) {
        if (busy) return t("cerveau.etat.telechargement", "Téléchargement en cours…");
        if (installed) {
            return switchOn()
                ? t("cerveau.etat.actif", "Activé. Fichiers vérifiés, mais aucune analyse n’est encore branchée.")
                : t("cerveau.etat.installe", "Installé et vérifié. Éteint.");
        }
        if (partial) return t("cerveau.etat.partiel", "Téléchargement partiel. Tu peux le reprendre.");
        return t("cerveau.etat.absent", "Non installé. Éteint.");
    }

    private void download() {
        if (busy) return;
        busy = true;
        progress = "";
        refresh.run();
        a.queue.submit(() -> {
            String error = null;
            try {
                cerveau.download((done, total) -> {
                    progress = total > 0
                        ? Math.round(100. * done / total) + " % (" + Refs.size(done) + " / " + Refs.size(total) + ")"
                        : Refs.size(done);
                    a.handler.post(() -> {
                        TextView v = progressView;
                        if (v != null) v.setText(progress);
                    });
                });
            } catch (Exception e) {
                error = e.getMessage() == null ? e.toString() : e.getMessage();
            }
            final String result = error;
            log("telechargement", result == null ? "" : result);
            busy = false;
            a.handler.post(() -> {
                if (result == null) a.note(t("cerveau.telecharge", "Cerveau installé et vérifié."), "info");
                else a.note(result, "error");
                refresh.run();
            });
        });
    }

    private void remove() {
        a.db.set(Cerveau.SETTING, false);
        a.queue.submit(() -> {
            cerveau.remove();
            log("suppression", "");
            a.handler.post(() -> {
                a.note(t("cerveau.supprime", "Cerveau supprimé. Le journal est conservé."), "info");
                refresh.run();
            });
        });
    }

    /** Une ligne du journal pour chaque téléchargement, activation ou suppression (sans texte analysé). */
    private void log(String kind, String reason) {
        if (!journalOn()) return;
        try {
            journal.append(true, CerveauJournal.event(kind, reason, "", "", Cerveau.MODEL_SHA256, Cerveau.TOKENIZER_REVISION, "[]"));
        } catch (IOException e) {
            a.handler.post(() -> a.report("journal-cerveau", e));
        }
    }

    /** Fenêtre du journal : les dernières entrées, puis Copier, Exporter et Effacer. */
    private void journalWindow() {
        LinearLayout s = a.sheet(t("cerveau.journal", "Journal du Cerveau"));
        u.add(s, u.small(CerveauJournal.WARNING), 6);
        a.queue.submit(() -> {
            String text;
            try {
                text = journal.read();
            } catch (IOException e) {
                a.handler.post(() -> a.report("journal-cerveau", e));
                return;
            }
            a.handler.post(() -> {
                if (text.isEmpty()) {
                    u.add(s, u.p(t("cerveau.journal.vide", "Aucun événement pour l’instant. Le journal se remplit au téléchargement, à l’activation et à la suppression.")), 8);
                } else {
                    for (String entry : tail(text, 200)) u.add(s, u.small(describe(entry)), 8);
                }
                u.add(s, u.button(t("cerveau.copier", "Copier"), "copy", () -> copy(text)), 12);
                u.add(s, u.button(t("cerveau.exporter", "Exporter…"), "upload", () -> a.createFile("application/x-ndjson", CerveauJournal.NAME, this::export)), 6);
                u.add(s, u.button(t("cerveau.journal.effacer", "Effacer le journal"), "trash", () -> a.confirm(
                    t("cerveau.journal.effacer.confirmer", "Effacer le journal du Cerveau ?"), () -> {
                        journal.clear();
                        a.note(t("cerveau.journal.efface", "Journal effacé."), "info");
                        a.dismiss();
                    })), 6);
            });
        });
    }

    private void copy(String text) {
        ClipboardManager clipboard = (ClipboardManager) a.getSystemService(Context.CLIPBOARD_SERVICE);
        clipboard.setPrimaryClip(ClipData.newPlainText(CerveauJournal.NAME, text));
        a.note(t("cerveau.copie", "Journal copié. Il contient le texte analysé."), "info");
    }

    /** Copie le journal vers le fichier choisi par l’utilisateur (sélecteur système, pas de chemin en dur). */
    private void export(Uri uri) {
        a.queue.submit(() -> {
            try {
                if (!journal.file().isFile()) throw new IOException("Journal vide : rien à exporter.");
                try (OutputStream out = a.getContentResolver().openOutputStream(uri)) {
                    if (out == null) throw new IOException("Destination indisponible.");
                    Files.copy(journal.file().toPath(), out);
                }
                a.handler.post(() -> a.note(t("cerveau.exporte", "Journal exporté. Il contient le texte analysé."), "info"));
            } catch (IOException e) {
                a.handler.post(() -> a.report("journal-cerveau", e));
            }
        });
    }

    private static java.util.List<String> tail(String text, int max) {
        java.util.ArrayList<String> lines = new java.util.ArrayList<>();
        try (BufferedReader r = new BufferedReader(new StringReader(text))) {
            for (String line; (line = r.readLine()) != null; ) if (!line.isEmpty()) lines.add(line);
        } catch (IOException ignored) {
            // Lecture d’une chaîne en mémoire : rien à faire.
        }
        return lines.subList(Math.max(0, lines.size() - max), lines.size());
    }

    /** Résumé lisible d’une ligne : date, nature, motif, et nombre de phrases. */
    static String describe(String line) {
        try {
            JSONObject e = new JSONObject(line);
            JSONArray phrases = e.optJSONArray("phrases");
            String motif = e.optString("motif", "");
            return e.optString("date", "") + " · " + e.optString("nature", "")
                + (motif.isEmpty() || "null".equals(motif) ? "" : " · " + motif)
                + (phrases == null || phrases.length() == 0 ? "" : " · " + phrases.length() + " phrase(s)");
        } catch (Exception bad) {
            return "Ligne illisible.";
        }
    }
}
