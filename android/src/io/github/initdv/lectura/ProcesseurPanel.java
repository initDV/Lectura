package io.github.initdv.lectura;

import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.Switch;
import java.io.IOException;
import java.io.InputStream;

/**
 * Bloc « Hologrammes » du menu Cerveau (650 fiches). Le réglage « ancien planificateur » reste activé par défaut :
 * dans ce cas le bloc n’affiche que ce réglage. Désactivé, les options du Cerveau apparaissent : elles se lancent sur
 * le texte de la zone de texte habituelle (pas de zone séparée). Rien n’est téléchargé sans confirmation.
 *
 * Le premier calcul des 650 vecteurs affiche une barre de progression ; ensuite le cache est réutilisé tant que le
 * modèle, le tokenizer et les textes ne changent pas.
 *
 * L’état est gardé au niveau de la classe : la page Cerveau est reconstruite à chaque rafraîchissement, et un
 * téléchargement ou une ouverture du moteur en cours doit survivre à ce rafraîchissement.
 */
final class ProcesseurPanel {
    private static ProcesseurPaquet paquet;
    private static String erreurPaquet;
    private static ProcesseurMoteur moteur;
    private static volatile boolean busy;
    private static volatile String etat = "";
    /** Premier calcul des vecteurs en cours : avancement fiches faites / total. */
    private static volatile boolean preparation;
    private static volatile int fait;
    private static volatile int total;
    private static volatile long dernierAffichage;
    private static Runnable refresh = () -> { };

    private ProcesseurPanel() {
    }

    /** Paquet Processeur chargé (ou null si refusé). Chargé une seule fois. */
    static ProcesseurPaquet paquetPret(MainActivity a) {
        if (paquet == null && erreurPaquet == null) chargerPaquet(a);
        return paquet;
    }

    /** Ajoute le bloc en tête de la page Cerveau. */
    static void ajouter(MainActivity a, LinearLayout root, Runnable rafraichir) {
        // Cerveau éteint : rien n’est ajouté, la page reste strictement identique à aujourd’hui.
        if (!a.db.settings.optBoolean(Cerveau.SETTING, Cerveau.DEFAULT_ENABLED)) return;
        refresh = rafraichir;
        boolean ancien = a.db.settings.optBoolean(ChoixHolo.SETTING, ChoixHolo.DEFAULT_ANCIEN);
        Ui u = a.ui;
        u.add(root, u.heading("Hologrammes : options du Cerveau", 3), 18);
        Switch sw = new Switch(a);
        u.style(sw, 15, u.text, 500);
        sw.setMinimumHeight(u.d(48));
        sw.setText("Ancien planificateur");
        sw.setChecked(ancien);
        sw.setEnabled(!busy);
        sw.setOnCheckedChangeListener((b, valeur) -> {
            if (busy) return;
            a.db.set(ChoixHolo.SETTING, valeur);
            refresh.run();
        });
        u.add(root, sw, 6);
        if (ancien) {
            u.add(root, u.small("Activé par défaut : Lectura génère comme avant. Désactive-le pour choisir les hologrammes phrase par phrase."), 4);
            return;
        }
        u.add(root, u.small("Les options se lancent sur le texte de la zone de texte habituelle. Rien n’est activé sans toi ; la vidéo n’utilise que les hologrammes que tu actives."), 4);
        if (paquetPret(a) == null) {
            u.add(root, u.p("Fiches : " + erreurPaquet), 8);
            return;
        }
        u.add(root, u.p("Fiches : " + paquet.fiches().size() + " (" + ProcesseurPaquet.DOMAINES + " domaines), empreintes vérifiées."), 8);
        ProcesseurModele modele = new ProcesseurModele(a.getFilesDir());
        boolean installe = modele.installe();
        u.add(root, u.p(installe ? "Modèle : installé. Vérifié à chaque ouverture." : "Modèle : non installé."), 4);
        if (preparation) {
            ProgressBar barre = new ProgressBar(a, null, android.R.attr.progressBarStyleHorizontal);
            barre.setMax(Math.max(1, total));
            barre.setProgress(fait);
            u.add(root, barre, 6);
        }
        if (etat.length() > 0) u.add(root, u.small(etat), 4);
        if (!installe) {
            u.add(root, u.button(busy ? "Téléchargement en cours…" : "Télécharger le modèle (≈ 118 Mo)", "download", true, false, () -> {
                if (!busy) a.confirm("Télécharger le modèle de phrases (≈ 118 Mo) ? Le Wi-Fi est conseillé. Les fichiers sont vérifiés (SHA-256) avant d’être utilisés.", () -> telecharger(a));
            }), 8);
            return;
        }
        u.add(root, u.button(busy ? "Préparation en cours…" : "Options du Cerveau pour ce texte", null, true, false, () -> {
            if (!busy) options(a);
        }), 14);
        u.add(root, u.button("Supprimer le modèle", "trash", false, true, () -> {
            if (!busy) a.confirm("Supprimer le modèle de phrases ? Le carnet des choix est conservé.", () -> supprimer(a));
        }), 6);
    }

    private static void chargerPaquet(MainActivity a) {
        try (InputStream in = a.getAssets().open(ProcesseurPaquet.ASSET)) {
            paquet = ProcesseurPaquet.lire(ProcesseurPaquet.octets(in));
        } catch (IOException | RuntimeException e) {
            erreurPaquet = "paquet refusé : " + e.getMessage();
        }
    }

    private static void telecharger(MainActivity a) {
        ProcesseurModele modele = new ProcesseurModele(a.getFilesDir());
        busy = true;
        etat = "Téléchargement en cours…";
        refresh.run();
        a.queue.submit(() -> {
            String erreur = null;
            try {
                modele.telecharger((done, total) -> progres(a, done, total));
            } catch (Exception e) {
                erreur = e.getMessage() == null ? e.toString() : e.getMessage();
            }
            final String fin = erreur;
            a.handler.post(() -> {
                busy = false;
                if (fin == null) {
                    etat = "";
                    a.note("Modèle installé et vérifié.", "info");
                } else {
                    etat = "Téléchargement interrompu : " + fin + ". Tu peux relancer : il reprendra.";
                    a.note(etat, "warn", 6000);
                }
                refresh.run();
            });
        });
    }

    private static void progres(MainActivity a, long done, long total) {
        long now = System.currentTimeMillis();
        if (now - dernierAffichage < 1000 && done < total) return;
        dernierAffichage = now;
        etat = "Téléchargement : " + (done / 1048576) + " Mo" + (total > 0 ? " sur " + (total / 1048576) + " Mo" : "");
        a.handler.post(refresh);
    }

    private static void supprimer(MainActivity a) {
        if (moteur != null) {
            moteur.close();
            moteur = null;
        }
        new ProcesseurModele(a.getFilesDir()).supprimer();
        etat = "Modèle supprimé. Le carnet des choix est conservé.";
        refresh.run();
    }

    /** Avancement du calcul des vecteurs : affichage limité à une mise à jour par 300 ms. */
    private static void avancementCalcul(MainActivity a, int f, int t) {
        fait = f;
        total = t;
        long now = System.currentTimeMillis();
        if (now - dernierAffichage < 300 && f < t) return;
        dernierAffichage = now;
        a.handler.post(refresh);
    }

    /**
     * Ouvre les options du Cerveau pour le texte courant. La première fois, le moteur calcule les 650 vecteurs
     * (barre de progression) ; ensuite c’est immédiat.
     */
    private static void options(MainActivity a) {
        String texte = a.project.text == null ? "" : a.project.text;
        if (texte.trim().isEmpty()) {
            a.note("Le texte est vide : écris ou colle le texte dans la zone de texte, puis reviens ici.", "info");
            return;
        }
        ProcesseurPaquet p = paquetPret(a);
        if (p == null) {
            a.note(erreurPaquet, "warn");
            return;
        }
        busy = true;
        preparation = true;
        fait = 0;
        total = p.fiches().size();
        etat = "Préparation : la première fois, plusieurs minutes pour " + total + " fiches. Ensuite, c’est immédiat.";
        refresh.run();
        a.queue.submit(() -> {
            String erreur = null;
            try {
                if (moteur == null) {
                    moteur = ProcesseurMoteur.ouvrir(p, new ProcesseurModele(a.getFilesDir()), (f, t) -> avancementCalcul(a, f, t));
                }
            } catch (Exception | LinkageError e) {
                erreur = e.getMessage() == null ? e.toString() : e.getMessage();
            }
            final String err = erreur;
            a.handler.post(() -> {
                busy = false;
                preparation = false;
                etat = "";
                refresh.run();
                if (err != null) {
                    a.note("Options impossibles : " + err, "warn", 6000);
                    return;
                }
                ChoixPhrases.ouvrir(a, p, moteur, texte);
            });
        });
    }
}
