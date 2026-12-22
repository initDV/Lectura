package io.github.initdv.lectura;

import android.view.View;
import android.widget.ScrollView;
import android.widget.LinearLayout;
import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

/**
 * Écran de choix des hologrammes avant la génération de la vidéo (contrat CONTRAT-LECTURA-ATLAS.md).
 *
 * Caché tant que le moteur n’est pas prêt : {@link #MOTEUR_PRET} reste faux tant que le modèle, l’index et les
 * textes Atlas (« C’est quoi », « Quand l’utiliser ») ne sont pas livrés. Quand le réglage « ancien planificateur »
 * est activé (par défaut), le planificateur actuel reste utilisé.
 *
 * Règles du contrat : aucune sélection par défaut ; une proposition n’est jamais une sélection ; « Je ne sais pas »
 * n’est jamais enregistré comme label ; « Chercher » ne sélectionne rien.
 */
final class ChoixHolo {
    /** Réglage : vrai = ancien planificateur (comportement actuel). */
    static final String SETTING = "planificateurAncien";
    static final boolean DEFAULT_ANCIEN = true;

    /** Faux tant que le modèle, l’index et les textes Atlas ne sont pas livrés. Ne pas passer à vrai avant. */
    static final boolean MOTEUR_PRET = false;

    /** Une carte proposée par le Cerveau. L’image n’est pas encore branchée (pas de référence livrée). */
    static final class Proposition {
        final String id, nom, quoi, quand;

        Proposition(String id, String nom, String quoi, String quand) {
            this.id = id;
            this.nom = nom;
            this.quoi = quoi;
            this.quand = quand;
        }
    }

    /** Fin de l’écran (choix enregistré, « Aucun » ou « Je ne sais pas »). */
    interface Fin {
        void fait();
    }

    /** Vrai seulement si le moteur est prêt ET que l’ancien planificateur est désactivé. */
    static boolean actif(MainActivity a) {
        return MOTEUR_PRET && !a.db.settings.optBoolean(SETTING, DEFAULT_ANCIEN);
    }

    /** Enregistre un choix dans le carnet local. Rien ne sort de l’appareil sans export explicite. */
    static void enregistrer(MainActivity a, String phrase, List<String> voisines, String fiche, boolean aucune) throws IOException {
        new CarnetHolo(new File(a.getFilesDir(), CarnetHolo.NAME))
            .ajouter(CarnetHolo.nouveau(phrase, voisines, a.project.title, fiche, aucune));
    }

    /** Construit l’écran. Aucun bouton n’est présélectionné. */
    static View construire(MainActivity a, String phrase, List<String> voisines, List<Proposition> propositions, Fin fin) {
        LinearLayout root = a.ui.col();
        root.setPadding(a.ui.d(16), a.ui.d(16), a.ui.d(16), a.ui.d(16));
        a.ui.add(root, a.ui.heading("Choisir les hologrammes", 2), 0);
        a.ui.add(root, a.ui.p(phrase), 8);
        if (propositions.isEmpty()) {
            a.ui.add(root, a.ui.small("Aucune proposition pour cette phrase."), 8);
        }
        for (Proposition p : propositions) {
            LinearLayout card = a.ui.card();
            a.ui.add(card, a.ui.heading(p.nom, 3), 0);
            a.ui.add(card, a.ui.p("C’est quoi : " + p.quoi), 6);
            a.ui.add(card, a.ui.p("Quand l’utiliser : " + p.quand), 4);
            a.ui.add(card, a.ui.button("Choisir", null, false, false, () -> {
                try {
                    enregistrer(a, phrase, voisines, p.id, false);
                    fin.fait();
                } catch (IOException e) {
                    a.note("Choix non enregistré : " + e.getMessage(), "warn");
                }
            }), 8);
            a.ui.add(root, card, 12);
        }
        a.ui.add(root, a.ui.button("Aucun", null, false, false, () -> {
            try {
                enregistrer(a, phrase, voisines, null, true);
                fin.fait();
            } catch (IOException e) {
                a.note("Choix non enregistré : " + e.getMessage(), "warn");
            }
        }), 16);
        a.ui.add(root, a.ui.button("Chercher", null, false, false, () ->
            a.note("La recherche dans tout l’Atlas arrive avec le moteur.", "info")), 8);
        a.ui.add(root, a.ui.button("Je ne sais pas", null, false, true, fin::fait), 8);
        ScrollView scroll = new ScrollView(a);
        scroll.addView(root);
        return scroll;
    }
}
