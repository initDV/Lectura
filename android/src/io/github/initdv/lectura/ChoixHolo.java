package io.github.initdv.lectura;

import android.graphics.Canvas;
import android.view.View;
import android.widget.EditText;
import android.widget.LinearLayout;
import java.io.ByteArrayInputStream;
import java.io.File;
import java.io.IOException;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Écran de choix des hologrammes (650 fiches, 10 domaines), présenté en feuille.
 *
 * Règles (CONTRAT-LECTURA-ATLAS.md) : aucune présélection (selection = null) : le carnet ne choisit rien ;
 * une proposition n’est jamais une sélection ; « Je ne sais pas » ne s’enregistre pas (unknown) ; « Chercher » ne
 * sélectionne rien ; « Aucune illustration » est un choix explicite (none) ; un choix trouvé par recherche est
 * enregistré avec source « search ». Le carnet reste sur le téléphone (CarnetHolo, export explicite seulement).
 *
 * Le réglage « ancien planificateur » reste activé par défaut : rien ne change dans la génération.
 */
final class ChoixHolo {
    /** Réglage : vrai = ancien planificateur (comportement actuel). */
    static final String SETTING = "planificateurAncien";
    static final boolean DEFAULT_ANCIEN = true;

    /** Dessins décodés une fois (écran principal seulement). */
    private static final Map<String, Svg> DESSINS = new HashMap<>();

    /** Vrai seulement si le modèle est installé ET que l’ancien planificateur est désactivé. */
    static boolean actif(MainActivity a) {
        return !a.db.settings.optBoolean(SETTING, DEFAULT_ANCIEN) && new ProcesseurModele(a.getFilesDir()).installe();
    }

    static File carnet(MainActivity a) {
        return new File(a.getFilesDir(), CarnetHolo.NAME);
    }

    /** Enregistre un choix dans le carnet local (mémoire globale de l’application, pas seulement par projet). */
    static void enregistrer(MainActivity a, String phrase, List<String> voisines, String fiche, boolean aucune, String source) throws IOException {
        String projet = a.project == null || a.project.title == null ? "" : a.project.title;
        new CarnetHolo(carnet(a)).ajouter(CarnetHolo.nouveau(phrase, voisines, projet, fiche, aucune, source));
    }

    /** Nombre maximal de cartes affichées pour une recherche (le reste est signalé, jamais dessiné). */
    static final int MAX_RESULTATS = 40;

    /** Affiche les propositions ; la recherche dans les 650 fiches remplace la liste. Aucune présélection. */
    static void afficher(MainActivity a, ProcesseurPaquet paquet, String phrase, List<String> voisines,
                         List<ProcesseurPaquet.Fiche> propositions) {
        LinearLayout r = a.sheet("Choisir les hologrammes", 16, true);
        a.ui.add(r, a.ui.p(phrase), 4);

        LinearLayout liste = a.ui.col();
        a.ui.add(r, liste, 10);
        remplir(a, liste, "Propositions pour cette phrase", propositions, phrase, voisines, CarnetHolo.SOURCE_CHOIX);

        final String[] requete = {""};
        LinearLayout barre = a.ui.row();
        EditText champ = a.ui.field("", "Chercher dans les " + ProcesseurPaquet.CARTES + " fiches", false, 80, s -> requete[0] = s);
        a.ui.grow(barre, champ);
        a.ui.add(r, barre, 14);
        a.ui.add(r, a.ui.button("Chercher", null, false, false, () -> {
            List<ProcesseurPaquet.Fiche> trouvees = paquet.chercher(requete[0]);
            String entete = trouvees.isEmpty()
                ? "Aucune fiche pour « " + requete[0].trim() + " »."
                : trouvees.size() + " fiche(s) pour « " + requete[0].trim() + " »"
                    + (trouvees.size() > MAX_RESULTATS ? " : les " + MAX_RESULTATS + " premières sont affichées, précise la recherche." : "");
            remplir(a, liste, entete, trouvees.subList(0, Math.min(MAX_RESULTATS, trouvees.size())), phrase, voisines, CarnetHolo.SOURCE_RECHERCHE);
        }), 6);

        a.ui.add(r, a.ui.button("Aucune illustration", null, false, false, () -> valider(a, phrase, voisines, null, true, CarnetHolo.SOURCE_AUCUNE)), 16);
        a.ui.add(r, a.ui.button("Je ne sais pas", null, false, true, () -> a.dismiss()), 8);
    }

    private static void remplir(MainActivity a, LinearLayout liste, String entete, List<ProcesseurPaquet.Fiche> fiches,
                                String phrase, List<String> voisines, String source) {
        liste.removeAllViews();
        a.ui.add(liste, a.ui.small(entete), 0);
        for (ProcesseurPaquet.Fiche f : fiches) {
            a.ui.add(liste, carte(a, f, phrase, voisines, source), 12);
        }
    }

    private static LinearLayout carte(MainActivity a, ProcesseurPaquet.Fiche f, String phrase, List<String> voisines, String source) {
        LinearLayout c = a.ui.card();
        View image = new View(a) {
            @Override protected void onDraw(Canvas canvas) {
                Svg s = dessin(f);
                if (s != null) s.fit(canvas, 0, 0, getWidth(), getHeight(), false);
            }
        };
        c.addView(image, new LinearLayout.LayoutParams(-1, a.ui.d(190)));
        a.ui.add(c, a.ui.heading(f.titre, 3), 10);
        a.ui.add(c, a.ui.p("C’est quoi : " + f.quoi), 6);
        a.ui.add(c, a.ui.p("Quand l’utiliser : " + f.quand), 4);
        a.ui.add(c, a.ui.small("Domaine : " + f.domaine), 4);
        a.ui.add(c, a.ui.button("Choisir", null, true, false, () -> valider(a, phrase, voisines, f.id, false, source)), 10);
        return c;
    }

    private static Svg dessin(ProcesseurPaquet.Fiche f) {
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

    private static void valider(MainActivity a, String phrase, List<String> voisines, String fiche, boolean aucune, String source) {
        try {
            enregistrer(a, phrase, voisines, fiche, aucune, source);
            a.note(aucune ? "Enregistré : aucune illustration." : "Choix enregistré dans le carnet de ce téléphone.", "info");
            a.dismiss();
        } catch (IOException e) {
            a.note("Choix non enregistré : " + e.getMessage(), "warn");
        }
    }
}
