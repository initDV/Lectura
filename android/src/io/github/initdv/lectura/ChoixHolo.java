package io.github.initdv.lectura;

import android.graphics.Canvas;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;
import java.io.ByteArrayInputStream;
import java.io.File;
import java.io.IOException;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Outils partagés des choix d’hologrammes (menu Cerveau, options par phrase, vidéo).
 *
 * Règles (CONTRAT-LECTURA-ATLAS.md) : aucune présélection (selection = null) : le carnet ne choisit rien ;
 * une proposition n’est jamais un choix ; « Aucun hologramme » est un choix explicite (none) ; un choix trouvé par
 * recherche est enregistré avec source « search ». Le carnet reste sur le téléphone (CarnetHolo, export explicite).
 *
 * Le nouveau système (choix par phrase) est le défaut. Le réglage « Planificateur historique » le remplace par
 * l’ancien planificateur automatique ; il ne change rien aux choix enregistrés.
 */
final class ChoixHolo {
    /** Réglage : vrai = Planificateur historique (automatique). Faux = choix par phrase (défaut). */
    static final String SETTING = "planificateurAncien";
    static final boolean DEFAULT_ANCIEN = false;
    /** Réglage : vrai = les hologrammes activés s’affichent (aperçu, lecture, export). Faux = aucun hologramme. */
    static final String AFFICHES = "hologrammesAffiches";
    static boolean affiches(MainActivity a) { return a.db.settings.optBoolean(AFFICHES, true); }

    /** Dessins décodés une fois. */
    private static final Map<String, Svg> DESSINS = new HashMap<>();

    private ChoixHolo() {
    }

    /** Vrai si la vidéo suit les choix activés (défaut) : aucun choix activé = aucun hologramme. */
    static boolean actif(MainActivity a) {
        return !a.db.settings.optBoolean(SETTING, DEFAULT_ANCIEN);
    }

    /**
     * Empreinte de tout ce qui change les hologrammes d’une vidéo : mode, carnet des choix, présence de l’Atlas.
     * Ajoutée à la signature de lecture : un choix modifié relance la préparation, même pour le même texte.
     */
    static String empreinte(MainActivity a) {
        File f = carnet(a);
        boolean atlas = new HoloAtlas(a.getFilesDir()).enabled();
        return (actif(a) ? "choix" : "historique") + "|" + f.length() + "|" + f.lastModified() + "|" + atlas + "|" + affiches(a);
    }

    static File carnet(MainActivity a) {
        return new File(a.getFilesDir(), CarnetHolo.NAME);
    }

    /** Enregistre un geste dans le carnet local (mémoire globale de l’application). fiche null + aucune false = désactivation. */
    static void enregistrer(MainActivity a, String phrase, String fiche, boolean aucune, String source) throws IOException {
        String projet = a.project == null || a.project.title == null ? "" : a.project.title;
        new CarnetHolo(carnet(a)).ajouter(CarnetHolo.nouveau(phrase, java.util.Collections.<String>emptyList(), projet, fiche, aucune, source));
    }

    /** Une carte d’hologramme : image, titre, et un bouton d’action. Le détail (« C’est quoi », « Quand l’utiliser ») reste replié. */
    static LinearLayout carte(MainActivity a, ProcesseurPaquet.Fiche f, String libelle, Runnable action) {
        return carte(a, f, libelle, action, true);
    }

    /** domaine faux quand l’indicateur sous la phrase l’affiche déjà. */
    static LinearLayout carte(MainActivity a, ProcesseurPaquet.Fiche f, String libelle, Runnable action, boolean domaine) {
        LinearLayout c = a.ui.card();
        View image = new View(a) {
            @Override protected void onDraw(Canvas canvas) {
                Svg s = dessin(f);
                if (s != null) s.fit(canvas, 0, 0, getWidth(), getHeight(), false);
            }
        };
        c.addView(image, new LinearLayout.LayoutParams(-1, a.ui.d(150)));
        a.ui.add(c, a.ui.heading(f.titre, 3), 10);
        LinearLayout detail = a.ui.col();
        detail.setVisibility(View.GONE);
        a.ui.add(detail, a.ui.p("C’est quoi : " + f.quoi), 6);
        a.ui.add(detail, a.ui.p("Quand l’utiliser : " + f.quand), 4);
        TextView[] voir = new TextView[1];
        voir[0] = a.ui.button("C’est quoi", null, false, true, () -> {
            boolean ouvert = detail.getVisibility() == View.VISIBLE;
            detail.setVisibility(ouvert ? View.GONE : View.VISIBLE);
            voir[0].setText(ouvert ? "C’est quoi" : "Masquer le détail");
        });
        a.ui.add(c, voir[0], 6);
        a.ui.add(c, detail, 0);
        if (domaine) a.ui.add(c, a.ui.small("Domaine : " + f.domaine), 4);
        if (libelle != null && action != null) a.ui.add(c, a.ui.button(libelle, null, true, false, action), 10);
        return c;
    }

    static Svg dessin(ProcesseurPaquet.Fiche f) {
        Svg s = DESSINS.get(f.id);
        if (s == null) {
            try {
                s = new Svg(new ByteArrayInputStream(f.svgBytes));
                DESSINS.put(f.id, s);
            } catch (Exception e) {
                return null;
            }
        }
        return s;
    }

    /** Titres des fiches présentes dans une liste (pour afficher un choix enregistré). */
    static String titre(List<ProcesseurPaquet.Fiche> fiches, String id) {
        if (id == null) return null;
        for (ProcesseurPaquet.Fiche f : fiches) if (f.id.equals(id)) return f.titre;
        return null;
    }
}
