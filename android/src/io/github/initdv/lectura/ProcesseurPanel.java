package io.github.initdv.lectura;

import android.widget.LinearLayout;
import android.widget.ProgressBar;
import java.io.IOException;
import java.io.InputStream;
import java.util.Collections;
import java.util.List;

/**
 * Bloc « Hologrammes : processeur » du menu Cerveau (650 fiches). Rien n’est téléchargé sans confirmation ; « Essayer
 * une phrase » n’apparaît qu’une fois le modèle installé et vérifié. Le premier calcul des 650 vecteurs affiche une
 * barre de progression ; ensuite le cache est réutilisé tant que le modèle, le tokenizer et les textes ne changent pas.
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
    private static String saisie = "";
    private static Runnable refresh = () -> { };

    private ProcesseurPanel() {
    }

    /** Ajoute le bloc en tête de la page Cerveau. */
    static void ajouter(MainActivity a, LinearLayout root, Runnable rafraichir) {
        // Réglage « ancien planificateur » activé (défaut) : la page Cerveau reste strictement identique à aujourd’hui.
        if (a.db.settings.optBoolean(ChoixHolo.SETTING, ChoixHolo.DEFAULT_ANCIEN)) return;
        refresh = rafraichir;
        if (paquet == null && erreurPaquet == null) chargerPaquet(a);
        ProcesseurModele modele = new ProcesseurModele(a.getFilesDir());
        Ui u = a.ui;
        u.add(root, u.heading("Hologrammes : processeur (" + ProcesseurPaquet.CARTES + " fiches)", 3), 18);
        u.add(root, u.small("Le modèle de phrases (environ 118 Mo) est téléchargé une seule fois, à ta demande, puis utilisé hors ligne. Les textes et images des fiches sont déjà dans l’application."), 4);
        u.add(root, u.p(paquet != null ? "Fiches : " + paquet.fiches().size() + " (" + ProcesseurPaquet.DOMAINES + " domaines), empreintes vérifiées." : "Fiches : " + erreurPaquet), 8);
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
        u.add(root, u.button("Supprimer le modèle", "trash", false, true, () -> {
            if (!busy) a.confirm("Supprimer le modèle de phrases ? Le carnet des choix est conservé.", () -> supprimer(a));
        }), 6);
        u.add(root, u.field(saisie, "Une phrase à essayer", false, 300, s -> saisie = s), 14);
        u.add(root, u.button(busy ? "Préparation en cours…" : "Essayer une phrase", null, true, false, () -> {
            if (!busy) essayer(a);
        }), 8);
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

    /** Ouvre le moteur (première fois : quelques minutes pour 650 fiches), propose 5 fiches, puis affiche l’écran de choix. */
    private static void essayer(MainActivity a) {
        String phrase = IndexFiches.phraseEssai(saisie);
        if (phrase == null) {
            a.note("Phrase vide : rien à essayer.", "info");
            return;
        }
        if (paquet == null) {
            a.note(erreurPaquet, "warn");
            return;
        }
        busy = true;
        preparation = true;
        fait = 0;
        total = paquet.fiches().size();
        etat = "Préparation : la première fois, plusieurs minutes pour " + total + " fiches. Ensuite, c’est immédiat.";
        refresh.run();
        a.queue.submit(() -> {
            List<ProcesseurPaquet.Fiche> resultat = Collections.emptyList();
            String erreur = null;
            try {
                if (moteur == null) moteur = ProcesseurMoteur.ouvrir(paquet, new ProcesseurModele(a.getFilesDir()),
                    (f, t) -> avancementCalcul(a, f, t));
                resultat = moteur.proposer("", phrase, "");
            } catch (Exception | LinkageError e) {
                erreur = e.getMessage() == null ? e.toString() : e.getMessage();
            }
            final List<ProcesseurPaquet.Fiche> fin = resultat;
            final String err = erreur;
            a.handler.post(() -> {
                busy = false;
                preparation = false;
                etat = "";
                refresh.run();
                if (err != null) {
                    a.note("Essai impossible : " + err, "warn", 6000);
                    return;
                }
                ChoixHolo.afficher(a, paquet, phrase, Collections.<String>emptyList(), fin);
            });
        });
    }
}
