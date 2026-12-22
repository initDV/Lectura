package io.github.initdv.lectura;

import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.res.AssetFileDescriptor;
import android.net.Uri;
import android.os.BatteryManager;
import android.os.Debug;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.Switch;
import android.widget.TextView;
import java.io.BufferedReader;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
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
        premierLancement();
    }

    /** Fichiers embarqués dans l’APK (le même paquet signé que la version installée). */
    private Cerveau.AssetSource assets() {
        return new Cerveau.AssetSource() {
            @Override public boolean exists(String path) {
                try (InputStream in = a.getAssets().open(path)) {
                    return true;
                } catch (IOException e) {
                    return false;
                }
            }
            @Override public long length(String path) {
                // Seul le modèle est stocké sans compression (fichier mappable) ; les autres tailles sont inconnues.
                try (AssetFileDescriptor fd = a.getAssets().openFd(path)) {
                    return fd.getLength();
                } catch (IOException e) {
                    return -1;
                }
            }
            @Override public InputStream open(String path) throws IOException {
                return a.getAssets().open(path);
            }
        };
    }

    /** Contenu UTF-8 d’un fichier de l’APK. Lève IOException si absent. */
    private String lireAsset(String path) throws IOException {
        java.io.ByteArrayOutputStream out = new java.io.ByteArrayOutputStream();
        try (InputStream in = a.getAssets().open(path)) {
            byte[] buf = new byte[8192];
            for (int n; (n = in.read(buf)) >= 0; ) out.write(buf, 0, n);
        }
        return new String(out.toByteArray(), java.nio.charset.StandardCharsets.UTF_8);
    }

    /** Référence de l’autocontrôle, lue depuis l’APK. Lève IOException si elle est absente ou altérée. */
    private VecteursAutocontrole.Reference referenceEmbarquee() throws IOException {
        try {
            return VecteursAutocontrole.lire(lireAsset(VecteursAutocontroleData.ASSET));
        } catch (IllegalArgumentException e) {
            throw new IOException(e.getMessage());
        }
    }

    /**
     * Premier lancement de cette version : installe le Cerveau embarqué (si besoin, avec vérification SHA-256) puis
     * lance l’autocontrôle en diagnostic. N’active rien ; l’interrupteur reste éteint.
     */
    private void premierLancement() {
        if (busy || !Cerveau.embarque(assets())) return;
        String version = Updater.installed(a);
        if (version.equals(a.db.settings.optString("cerveauVerifie"))) return;
        // Une seule tentative par version. Sans ce repère, une installation ou un autocontrôle en échec
        // reconstruisait la page Voix à chaque fin d’opération, et la relançait sans fin.
        if (version.equals(a.db.settings.optString("cerveauEssai"))) return;
        a.db.set("cerveauEssai", version);
        installerEmbarque(true);
    }

    private void installerEmbarque(boolean puisAutocontrole) {
        if (busy) return;
        busy = true;
        progress = "";
        refresh.run();
        a.queue.submit(() -> {
            String error = null;
            try {
                cerveau.installerEmbarque(assets(), (done, total) -> {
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
            log("installation", result == null ? "" : result);
            busy = false;
            a.handler.post(() -> {
                if (result != null) {
                    busy = false;
                    a.note(result, "error");
                    refresh.run();
                } else if (puisAutocontrole) {
                    autocontrole(false);
                } else {
                    a.note(t("cerveau.telecharge", "Cerveau installé et vérifié."), "info");
                    refresh.run();
                }
            });
        });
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

        ProcesseurPanel.ajouter(a, root, refresh);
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
            if (busy) return;
            if (!value) {
                a.db.set(Cerveau.SETTING, false);
                log("activation", "eteint");
                refresh.run();
                return;
            }
            if (!cerveau.installed()) {
                sw.setChecked(false);
                a.note(t("cerveau.activer.avant", "Télécharge d’abord le modèle et le tokenizer."), "warn");
                return;
            }
            String refus = cerveau.tokenizerRefusal();
            if (refus != null) {
                sw.setChecked(false);
                a.note(t("cerveau.activer.refus", "Activation refusée : le tokenizer ne passe pas l’autocontrôle (") + refus + ").", "warn");
                log("activation", "refusee");
                return;
            }
            // Allumer exige l’autocontrôle des vecteurs. Il démarre d’abord : le retour à « éteint » ci-dessous est alors ignoré.
            autocontrole(true);
            sw.setChecked(false);
        });
        u.add(root, sw, 10);

        if (!installed && !busy) {
            String size = t("cerveau.taille", "113 Mo de modèle et 17 Mo de tokenizer");
            if (!Cerveau.MODEL_URL.isEmpty()) {
                u.add(root, u.button(partial ? t("cerveau.reprendre", "Reprendre le téléchargement") : t("cerveau.telecharger", "Télécharger le Cerveau"),
                    "download", true, false, () -> a.confirm(size + ". Le Wi‑Fi est conseillé. Les fichiers sont vérifiés (SHA-256) avant installation.", this::download)), 8);
            }
            if (Cerveau.embarque(assets())) {
                u.add(root, u.button(t("cerveau.installerEmbarque", "Installer le Cerveau embarqué"), "download", true, false, () -> installerEmbarque(true)), 8);
            }
            u.add(root, u.button(t("cerveau.importer", "Importer un fichier téléchargé…"), "upload", () -> a.pick("*/*", this::importFile)), 8);
        }
        if (installed && !busy) {
            u.add(root, u.button(t("cerveau.mesurer", "Mesurer (diagnostic, n’active rien)"), "chevron", () -> autocontrole(false)), 8);
            EditText essai = u.field("", t("cerveau.essai.indice", "Une phrase à essayer"), false, 300, s -> { });
            u.add(root, essai, 8);
            u.add(root, u.button(t("cerveau.essai", "Essayer une phrase"), "chevron", () -> essayer(essai.getText().toString())), 8);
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
        // Planificateur d’hologrammes : l’ancien reste actif par défaut. Le nouveau écran de choix reste caché tant que le moteur n’est pas prêt.
        Switch ancien = new Switch(a);
        u.style(ancien, 15, u.text, 500);
        ancien.setMinimumHeight(u.d(48));
        ancien.setText(t("cerveau.planificateur.ancien", "Utiliser l’ancien planificateur d’hologrammes"));
        ancien.setChecked(a.db.settings.optBoolean(ChoixHolo.SETTING, ChoixHolo.DEFAULT_ANCIEN));
        ancien.setOnCheckedChangeListener((b, value) -> a.db.set(ChoixHolo.SETTING, value));
        u.add(root, ancien, 10);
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

    /** Importe le fichier choisi (modèle ou tokenizer, reconnu par son SHA-256). Rien n’est installé sinon. */
    private void importFile(Uri uri) {
        if (busy || uri == null) return;
        busy = true;
        progress = "";
        refresh.run();
        a.queue.submit(() -> {
            String erreur;
            try (InputStream in = a.getContentResolver().openInputStream(uri)) {
                if (in == null) throw new IOException("fichier illisible");
                erreur = cerveau.importer(in);
            } catch (Exception e) {
                erreur = e.getMessage() == null ? e.toString() : e.getMessage();
            }
            final String result = erreur;
            log("importation", result == null ? "acceptee" : "refusee");
            busy = false;
            a.handler.post(() -> {
                if (result == null) a.note(t("cerveau.importe", "Fichier reconnu, copié et vérifié."), "info");
                else a.note(result, "error");
                refresh.run();
            });
        });
    }

    /**
     * Autocontrôle des vecteurs. Allumer exige qu’il réussisse ; il charge l’encodeur, donc mesure le premier chargement.
     * Le diagnostic (activer = false) mesure et affiche le résultat sans rien allumer.
     */
    private void autocontrole(boolean activer) {
        if (busy) return;
        busy = true;
        progress = "";
        refresh.run();
        a.queue.submit(() -> {
            CerveauMesure m = new CerveauMesure();
            try {
                mesurer(m);
            } catch (Exception e) {
                m.erreur = e.getMessage() == null ? e.toString() : e.getMessage();
            }
            boolean ok = m.vecteursOk && m.erreur == null;
            String motif = m.erreur != null ? m.erreur : m.vecteursMotif;
            try {
                String atlasJournal = m.indexStatut.equals("chargé") ? IndexFiches.ATLAS_SHA256 : "";
                journal.append(journalOn(), CerveauJournal.event(activer ? "activation" : "mesure", ok ? "vecteurs_ok" : motif, atlasJournal, m.indexStatut,
                    Cerveau.MODEL_SHA256, Cerveau.TOKENIZER_REVISION, m.lignesJson(), m.json()));
            } catch (IOException e) {
                a.handler.post(() -> a.report("journal-cerveau", e));
            }
            busy = false;
            if (!activer && ok) a.db.set("cerveauVerifie", Updater.installed(a));
            a.handler.post(() -> {
                if (activer && ok) {
                    a.db.set(Cerveau.SETTING, true);
                    a.note(t("cerveau.activer.sansMoteur", "Activé. Aucune analyse n’est encore branchée : les placements sont inchangés."), "info");
                } else if (activer) {
                    a.note(t("cerveau.activer.refusVecteurs", "Activation refusée : autocontrôle des vecteurs. ") + motif, "warn");
                } else {
                    LinearLayout s = a.sheet(t("cerveau.mesure.titre", "Mesure du Cerveau"));
                    u.add(s, u.small(m.resume()), 6);
                    u.add(s, u.button(t("cerveau.copier", "Copier"), "copy", () -> copy(m.json())), 12);
                }
                refresh.run();
            });
        });
    }

    /**
     * Essai d’une phrase tapée : encodée, comparée à l’index, résultat affiché et journalisé.
     * Phrase vide = ignorée (rien n’est encodé ni journalisé). N’active rien et ne classe aucun hologramme.
     */
    private void essayer(String saisie) {
        String phrase = IndexFiches.phraseEssai(saisie);
        if (phrase == null) {
            a.note(t("cerveau.essai.vide", "Phrase vide : rien à essayer."), "info");
            return;
        }
        if (busy) return;
        busy = true;
        progress = "";
        refresh.run();
        a.queue.submit(() -> {
            String motif = "";
            String atlas = "";
            String etat = "non chargé";
            String ligne = "[]";
            StringBuilder resultat = new StringBuilder();
            try {
                String refus = cerveau.tokenizerRefusal();
                if (refus != null) throw new IOException("tokenizer refusé : " + refus);
                Tokenizer tokenizer = Tokenizer.load(cerveau.tokenizer());
                try (E5Encoder encoder = new E5Encoder(new OrtLocal(), cerveau.model(), tokenizer, CerveauMesure.THREADS)) {
                    IndexFiches index;
                    try {
                        index = IndexFiches.lire(lireAsset(IndexFiches.ASSET), Cerveau.MODEL_SHA256, Cerveau.TOKENIZER_SHA256);
                    } catch (IllegalArgumentException e) {
                        etat = "invalidé : " + e.getMessage();
                        throw new IOException(e.getMessage());
                    }
                    atlas = IndexFiches.ATLAS_SHA256;
                    etat = "chargé";
                    Top3.Result r = index.rang(encoder.embed(phrase, true));
                    for (int i = 0; i < r.ids.length; i++) {
                        resultat.append(i + 1).append(". ").append(index.titre(r.ids[i]))
                            .append(" · ").append(String.format(java.util.Locale.ROOT, "%.4f", r.scores[i])).append('\n');
                    }
                    resultat.append("Écart top1-top2 : ").append(CerveauMesure.num(Double.isNaN(r.gap) ? null : r.gap))
                        .append(" · fiches proches du top1 : ").append(r.nearTop1Count);
                    ligne = "[" + CerveauJournal.lineJson(1, phrase, r.ids, r.scores, "essai", r.gap, r.nearTop1Count) + "]";
                }
            } catch (Exception e) {
                motif = e.getMessage() == null ? e.toString() : e.getMessage();
            }
            final String texte = motif.isEmpty() ? resultat.toString() : t("cerveau.essai.echec", "Essai impossible : ") + motif;
            try {
                journal.append(journalOn(), CerveauJournal.event("essai", motif, atlas, etat, Cerveau.MODEL_SHA256,
                    Cerveau.TOKENIZER_REVISION, ligne));
            } catch (IOException e) {
                a.handler.post(() -> a.report("journal-cerveau", e));
            }
            busy = false;
            a.handler.post(() -> {
                LinearLayout s = a.sheet(t("cerveau.essai.titre", "Essai du Cerveau"));
                u.add(s, u.small(texte), 6);
                refresh.run();
            });
        });
    }

    /** Une passe complète : tokenizer, premier chargement, encodage des textes de référence, comparaison, top-3 de diagnostic. */
    private void mesurer(CerveauMesure m) throws Exception {
        m.temperatureDebutC = temperatureC(a);
        m.memoireDebutKo = pic();
        String refus = cerveau.tokenizerRefusal();
        if (refus != null) throw new IOException("tokenizer refusé : " + refus);
        long t0 = System.nanoTime();
        Tokenizer tokenizer = Tokenizer.load(cerveau.tokenizer());
        try (E5Encoder encoder = new E5Encoder(new OrtLocal(), cerveau.model(), tokenizer, CerveauMesure.THREADS)) {
            m.chargementMs = CerveauMesure.ms(t0);
            m.memoireChargementKo = pic();
            VecteursAutocontrole.Reference ref = referenceEmbarquee();
            if (!Cerveau.MODEL_SHA256.equals(ref.modeleSha256)) throw new IOException("référence : modèle différent de l’empreinte épinglée");
            String[] textes = ref.textes;
            float[][] produits = new float[textes.length][];
            for (int i = 0; i < textes.length; i++) {
                long t = System.nanoTime();
                produits[i] = encoder.embed(textes[i], ref.requete[i]);
                m.encodageMs.add(CerveauMesure.ms(t));
            }
            VecteursAutocontrole.Verdict v = VecteursAutocontrole.verifier(ref.vecteurs, produits);
            m.vecteursOk = v.ok;
            m.vecteursMotif = v.ok ? "" : v.motif + " · cosinus réels : " + VecteursAutocontrole.diagnostic(ref, v);
            m.cosinusMin = Double.isNaN(v.cosinusMin) ? null : v.cosinusMin;
            // Top-3 de diagnostic : chaque texte de référence contre les autres. Ce n’est pas l’index des fiches.
            for (int q = 0; q < produits.length; q++) {
                float[][] autres = new float[produits.length - 1][];
                String[] ids = new String[produits.length - 1];
                for (int i = 0, k = 0; i < produits.length; i++) {
                    if (i == q) continue;
                    autres[k] = produits[i];
                    ids[k] = String.format(java.util.Locale.ROOT, "ref-%02d", i + 1);
                    k++;
                }
                long t = System.nanoTime();
                Top3.Result r = Top3.rank(produits[q], autres, ids);
                m.top3Ms.add(CerveauMesure.ms(t));
                m.lignesTop3.add(CerveauJournal.lineJson(q + 1, textes[q], r.ids, r.scores, "diagnostic", r.gap, r.nearTop1Count));
            }
            // Index des fiches : chargé et vérifié (empreintes Atlas, modèle, tokenizer). Une empreinte différente l’invalide ;
            // rien n’est alors classé. Les textes de référence servent de requêtes ; rien n’est activé.
            IndexFiches index = null;
            if (assets().exists(IndexFiches.ASSET)) {
                long ti = System.nanoTime();
                try {
                    index = IndexFiches.lire(lireAsset(IndexFiches.ASSET), Cerveau.MODEL_SHA256, Cerveau.TOKENIZER_SHA256);
                    m.indexChargementMs = CerveauMesure.ms(ti);
                    m.indexCartes = index.taille();
                    m.indexStatut = "chargé";
                } catch (IOException | IllegalArgumentException e) {
                    m.indexStatut = "invalidé : " + e.getMessage();
                }
            }
            if (index != null) {
                for (int q = 0; q < textes.length; q++) {
                    long t = System.nanoTime();
                    float[] requete = encoder.embed(textes[q], true);
                    Top3.Result r = index.rang(requete);
                    m.indexTop3Ms.add(CerveauMesure.ms(t));
                    m.lignesTop3.add(CerveauJournal.lineJson(q + 1, textes[q], r.ids, r.scores, "index-fiches", r.gap, r.nearTop1Count));
                }
            }
        }
        m.memoirePicKo = pic();
        m.tasNatifKo = Debug.getNativeHeapAllocatedSize() / 1024;
        m.temperatureFinC = temperatureC(a);
    }

    /** Température de la batterie (lecture sans permission) en °C ; null si absente. */
    static Double temperatureC(Context c) {
        Intent i = c.registerReceiver(null, new IntentFilter(Intent.ACTION_BATTERY_CHANGED));
        if (i == null) return null;
        int t = i.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, Integer.MIN_VALUE);
        return t == Integer.MIN_VALUE ? null : t / 10.0;
    }

    /** VmHWM de /proc/self/status : pic de mémoire résidente en kilo-octets ; -1 si illisible. */
    static long pic() {
        try (BufferedReader r = new BufferedReader(new java.io.FileReader("/proc/self/status"))) {
            for (String line; (line = r.readLine()) != null; ) {
                if (line.startsWith("VmHWM:")) return Long.parseLong(line.replaceAll("[^0-9]", ""));
            }
        } catch (IOException | NumberFormatException e) {
            // Lecture facultative : -1 signale l’absence de mesure.
        }
        return -1;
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
