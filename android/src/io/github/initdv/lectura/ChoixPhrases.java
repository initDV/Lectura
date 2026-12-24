package io.github.initdv.lectura;

import android.view.View;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import java.io.IOException;
import java.text.Normalizer;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * Options du Cerveau pour le texte de Lectura (zone de texte habituelle), phrase par phrase.
 *
 * Chaque phrase montre UNE proposition (image, « C’est quoi », « Quand l’utiliser »), jamais choisie d’office.
 * L’utilisateur active celle-ci, en voit d’autres, cherche dans les fiches, ou écrit « Aucun hologramme ».
 * Un seul hologramme par phrase. Désactiver un choix l’efface de l’apprentissage (rejeu depuis le carnet).
 * Une proposition affichée sans geste n’écrit rien dans le carnet : elle n’apprend rien.
 */
final class ChoixPhrases {
    static final int PROPOSITIONS = 5;
    static final int RESULTATS = 5;

    private static final Map<String, String> RECHERCHES = new HashMap<>();
    private static final Map<String, List<ProcesseurPaquet.Fiche>> TROUVEES = new HashMap<>();
    /** Mots qui ne déclenchent jamais un indicateur, même s’ils figurent dans les deux textes. */
    private static final Set<String> VIDES = new HashSet<>(Arrays.asList("des", "les", "une", "pour", "dans", "avec", "sans", "sur", "par", "qui", "que", "est", "pas", "aux", "une", "son", "ses", "leur"));

    /** Session affichée (pour redessiner sans recalculer quand on ouvre « Voir les autres » ou revient à la phrase). */
    private static Session session;

    private static final class Session {
        final MainActivity a;
        final ProcesseurPaquet paquet;
        final ProcesseurMoteur moteur;
        final String texte;
        LinearLayout liste;
        List<Ligne> lignes = Collections.emptyList();
        /** Vrai une fois le calcul fait : les lignes sont alors fiables. */
        boolean calcule;

        Session(MainActivity a, ProcesseurPaquet paquet, ProcesseurMoteur moteur, String texte, LinearLayout liste) {
            this.a = a;
            this.paquet = paquet;
            this.moteur = moteur;
            this.texte = texte;
            this.liste = liste;
        }
    }

    /** Une phrase et son état. propositions : au plus {@link #PROPOSITIONS} fiches, du meilleur au moins bon. */
    static final class Ligne {
        final String phrase;
        final String fiche;
        final boolean aucune;
        final List<ProcesseurPaquet.Fiche> propositions;

        Ligne(String phrase, String fiche, boolean aucune, List<ProcesseurPaquet.Fiche> propositions) {
            this.phrase = phrase;
            this.fiche = fiche;
            this.aucune = aucune;
            this.propositions = propositions;
        }
    }

    private ChoixPhrases() {
    }

    /** Ouvre la feuille d’options pour ce texte. Le calcul se fait hors fil principal. */
    static void ouvrir(MainActivity a, ProcesseurPaquet paquet, ProcesseurMoteur moteur, String texte) {
        Session s = new Session(a, paquet, moteur, texte, null);
        session = s;
        montrer(s, null);
        recalculer(s);
    }

    /**
     * Affiche la liste dans une feuille neuve. Si une clé de phrase est donnée, la liste défile jusqu’à cette phrase
     * (retour depuis « Voir les autres »). Rien n’est recalculé ici : les lignes déjà calculées sont réutilisées.
     */
    private static void montrer(Session s, String cle) {
        LinearLayout r = s.a.sheet("Options du Cerveau", 16, true);
        LinearLayout liste = s.a.ui.col();
        s.a.ui.add(r, liste, 8);
        s.liste = liste;
        if (s.calcule) {
            afficher(s);
        } else {
            s.a.ui.add(liste, s.a.ui.small("Calcul des propositions…"), 0);
        }
        if (cle != null) liste.post(() -> defiler(liste, cle));
    }

    /** Fait défiler la feuille jusqu’à la carte de la phrase « cle ». */
    private static void defiler(LinearLayout liste, String cle) {
        for (int i = 0; i < liste.getChildCount(); i++) {
            View v = liste.getChildAt(i);
            if (!cle.equals(v.getTag())) continue;
            int y = 0;
            View x = v;
            while (x != null && !(x instanceof ScrollView)) {
                y += x.getTop();
                x = x.getParent() instanceof View ? (View) x.getParent() : null;
            }
            if (x instanceof ScrollView) ((ScrollView) x).scrollTo(0, Math.max(0, y - 16));
            return;
        }
    }

    private static void recalculer(Session s) {
        s.a.queue.submit(() -> {
            try {
                List<Ligne> lignes = calculer(s.a, s.paquet, s.moteur, s.texte);
                s.a.handler.post(() -> {
                    if (session != s) return;
                    s.lignes = lignes;
                    s.calcule = true;
                    afficher(s);
                });
            } catch (Exception | LinkageError e) {
                String message = e.getMessage() == null ? e.toString() : e.getMessage();
                s.a.handler.post(() -> s.a.note("Options impossibles : " + message, "warn", 6000));
            }
        });
    }

    /**
     * Calcul : rejoue l’apprentissage depuis les étiquettes courantes du carnet, puis classe les fiches pour chaque
     * phrase. Ne modifie rien. Les fiches inconnues du paquet sont ignorées.
     */
    static List<Ligne> calculer(MainActivity a, ProcesseurPaquet paquet, ProcesseurMoteur moteur, String texte) throws Exception {
        List<CarnetHolo.Choix> lignes = new CarnetHolo(ChoixHolo.carnet(a)).lire();
        String[] ids = ids(paquet);
        Set<String> connues = new HashSet<>(java.util.Arrays.asList(ids));
        List<PersonalRanker.Exemple> exemples = new ArrayList<>();
        for (ApprentissageChoix.Etiquette e : ApprentissageChoix.etiquettes(lignes)) {
            if (e.fiche != null && !connues.contains(e.fiche)) continue;
            exemples.add(new PersonalRanker.Exemple(moteur.requete(e.phrase), e.fiche));
        }
        PersonalRanker ranker = new PersonalRanker();
        ranker.rejouer(exemples, moteur.vecteurs(), ids);

        Map<String, CarnetHolo.Choix> derniers = ApprentissageChoix.derniers(lignes);
        List<Ligne> out = new ArrayList<>();
        for (int[] b : ApprentissageChoix.phrases(texte)) {
            String phrase = texte.substring(b[0], b[1]);
            String fiche = ApprentissageChoix.fichePour(derniers, phrase);
            boolean aucune = ApprentissageChoix.aucunePour(derniers, phrase);
            List<ProcesseurPaquet.Fiche> props = new ArrayList<>();
            if (fiche == null && !aucune) {
                for (PersonalRanker.Rang r : ranker.proposer(moteur.requete(phrase), moteur.vecteurs(), ids, PROPOSITIONS)) {
                    props.add(paquet.fiches().get(r.index));
                }
            }
            out.add(new Ligne(phrase, fiche, aucune, props));
        }
        return out;
    }

    /**
     * Hologrammes à montrer dans la vidéo : exactement les fiches activées, une par phrase, en ordre de texte.
     * Lu dans le carnet seulement (pas de calcul de modèle) ; vide si rien n’est activé ou si le carnet est illisible.
     */
    static List<HoloPreplanner.Placement> placements(MainActivity a, ProcesseurPaquet paquet, String texte) {
        List<HoloPreplanner.Placement> out = new ArrayList<>();
        if (paquet == null || texte == null) return out;
        try {
            Map<String, CarnetHolo.Choix> derniers = ApprentissageChoix.derniers(new CarnetHolo(ChoixHolo.carnet(a)).lire());
            for (int[] b : ApprentissageChoix.phrases(texte)) {
                String fiche = ApprentissageChoix.fichePour(derniers, texte.substring(b[0], b[1]));
                if (fiche == null) continue;
                ProcesseurPaquet.Fiche f = trouver(paquet, fiche);
                if (f != null) out.add(new HoloPreplanner.Placement(f.id, f.titre, b[0], b[1], 1.0));
            }
        } catch (IOException e) {
            return new ArrayList<>();
        }
        return out;
    }

    /**
     * Bilan pour l’écran de lecture : {activés dans le texte, activés dont la fiche est dans le paquet installé}.
     * Sans paquet, la seconde valeur est 0. Ne lit que le carnet.
     */
    static int[] bilan(MainActivity a, ProcesseurPaquet paquet, String texte) {
        int[] out = new int[2];
        if (texte == null) return out;
        try {
            Map<String, CarnetHolo.Choix> derniers = ApprentissageChoix.derniers(new CarnetHolo(ChoixHolo.carnet(a)).lire());
            for (int[] b : ApprentissageChoix.phrases(texte)) {
                String fiche = ApprentissageChoix.fichePour(derniers, texte.substring(b[0], b[1]));
                if (fiche == null) continue;
                out[0]++;
                if (paquet != null && trouver(paquet, fiche) != null) out[1]++;
            }
        } catch (IOException e) {
            return new int[2];
        }
        return out;
    }

    /** Catalogue des hologrammes du paquet, pour la vidéo quand les choix pilotent la génération. */
    static HoloCatalog catalogue(ProcesseurPaquet paquet) {
        List<HoloCatalog.Item> items = new ArrayList<>();
        for (ProcesseurPaquet.Fiche f : paquet.fiches()) {
            items.add(new HoloCatalog.Item(f.id, f.titre, f.svgBytes, new HoloTriggers.Entry(f.id, f.titre, new ArrayList<String>())));
        }
        return HoloCatalog.depuisItems(items);
    }

    private static String[] ids(ProcesseurPaquet paquet) {
        List<ProcesseurPaquet.Fiche> fiches = paquet.fiches();
        String[] ids = new String[fiches.size()];
        for (int i = 0; i < ids.length; i++) ids[i] = fiches.get(i).id;
        return ids;
    }

    private static ProcesseurPaquet.Fiche trouver(ProcesseurPaquet paquet, String id) {
        for (ProcesseurPaquet.Fiche f : paquet.fiches()) if (f.id.equals(id)) return f;
        return null;
    }

    private static void afficher(Session s) {
        MainActivity a = s.a;
        LinearLayout liste = s.liste;
        liste.removeAllViews();
        List<Ligne> lignes = s.lignes;
        int activees = 0;
        int aucunes = 0;
        for (Ligne l : lignes) {
            if (l.fiche != null) activees++;
            else if (l.aucune) aucunes++;
        }
        a.ui.add(liste, a.ui.small(lignes.size() + " phrase(s) : " + activees + " avec un hologramme activé, "
            + aucunes + " sans hologramme, " + (lignes.size() - activees - aucunes) + " à décider."), 0);
        if (lignes.isEmpty()) {
            a.ui.add(liste, a.ui.small("Le texte est vide : écris ou colle le texte dans la zone de texte, puis reviens ici."), 8);
            return;
        }
        int n = 0;
        for (Ligne l : lignes) {
            n++;
            a.ui.add(liste, carte(s, l, n, lignes.size()), 14);
        }
    }

    private static LinearLayout carte(Session s, Ligne l, int n, int total) {
        MainActivity a = s.a;
        LinearLayout c = a.ui.card();
        String cle = ApprentissageChoix.cle(l.phrase);
        c.setTag(cle);
        a.ui.add(c, a.ui.small("Phrase " + n + " sur " + total), 0);
        a.ui.add(c, a.ui.p("« " + l.phrase + " »"), 4);
        if (l.fiche != null) {
            ProcesseurPaquet.Fiche f = trouver(s.paquet, l.fiche);
            a.ui.add(c, a.ui.small("Hologramme activé par toi :"), 10);
            if (f != null) {
                a.ui.add(c, ChoixHolo.carte(a, f, "Désactiver ce choix", () -> geste(s, l.phrase, null, false, CarnetHolo.SOURCE_CHOIX)), 8);
            } else {
                a.ui.add(c, a.ui.button("Désactiver ce choix", null, true, false, () -> geste(s, l.phrase, null, false, CarnetHolo.SOURCE_CHOIX)), 8);
            }
            return c;
        }
        if (l.aucune) {
            a.ui.add(c, a.ui.p("Aucun hologramme pour cette phrase."), 10);
            a.ui.add(c, a.ui.button("Changer d’avis", null, false, false, () -> geste(s, l.phrase, null, false, CarnetHolo.SOURCE_CHOIX)), 8);
            return c;
        }
        if (l.propositions.isEmpty()) {
            a.ui.add(c, a.ui.small("Aucune proposition pour cette phrase."), 10);
            return c;
        }
        ProcesseurPaquet.Fiche premiere = l.propositions.get(0);
        a.ui.add(c, a.ui.small("Proposition :"), 10);
        a.ui.add(c, a.ui.small(indicateur(l.phrase, premiere)), 4);
        a.ui.add(c, ChoixHolo.carte(a, premiere, "Activer cet hologramme",
            () -> geste(s, l.phrase, premiere.id, false, CarnetHolo.SOURCE_CHOIX), false), 8);
        a.ui.add(c, a.ui.button("Voir les autres", null, false, true, () -> voirLesAutres(s, l)), 6);
        a.ui.add(c, a.ui.button("Aucun hologramme pour cette phrase", null, false, true,
            () -> geste(s, l.phrase, null, true, CarnetHolo.SOURCE_AUCUNE)), 6);

        String saisie = RECHERCHES.containsKey(cle) ? RECHERCHES.get(cle) : "";
        LinearLayout barre = a.ui.row();
        a.ui.grow(barre, a.ui.field(saisie, "Chercher une autre fiche", false, 80, t -> RECHERCHES.put(cle, t)));
        a.ui.add(c, barre, 10);
        a.ui.add(c, a.ui.button("Chercher", null, false, true, () -> {
            String requete = RECHERCHES.containsKey(cle) ? RECHERCHES.get(cle) : "";
            List<ProcesseurPaquet.Fiche> trouvees = s.paquet.chercher(requete);
            TROUVEES.put(cle, new ArrayList<>(trouvees.subList(0, Math.min(RESULTATS, trouvees.size()))));
            afficher(s);
        }), 6);
        List<ProcesseurPaquet.Fiche> resultats = TROUVEES.get(cle);
        if (resultats != null) {
            if (resultats.isEmpty()) {
                a.ui.add(c, a.ui.small("Aucune fiche trouvée pour cette recherche."), 8);
            }
            for (ProcesseurPaquet.Fiche f : resultats) {
                a.ui.add(c, ChoixHolo.carte(a, f, "Activer cet hologramme",
                    () -> geste(s, l.phrase, f.id, false, CarnetHolo.SOURCE_RECHERCHE)), 8);
            }
        }
        return c;
    }

    /**
     * Fenêtre séparée : toutes les propositions de la phrase, images et « C’est quoi ». Rien n’est présélectionné.
     * Activer une fiche (ou revenir) ramène à la même phrase dans la liste.
     */
    private static void voirLesAutres(Session s, Ligne l) {
        MainActivity a = s.a;
        String cle = ApprentissageChoix.cle(l.phrase);
        LinearLayout r = a.sheet("Autres propositions", 16, true);
        a.ui.add(r, a.ui.p("« " + l.phrase + " »"), 0);
        for (ProcesseurPaquet.Fiche f : l.propositions) {
            a.ui.add(r, a.ui.small(indicateur(l.phrase, f)), 14);
            a.ui.add(r, ChoixHolo.carte(a, f, "Activer cet hologramme", () -> {
                a.dismiss();
                geste(s, l.phrase, f.id, false, CarnetHolo.SOURCE_CHOIX);
                montrer(s, cle);
            }), 6);
        }
        a.ui.add(r, a.ui.button("Retour à la phrase", null, false, true, () -> {
            a.dismiss();
            montrer(s, cle);
        }), 14);
    }

    /**
     * Indicateur sous une phrase : les mots déclencheurs de la fiche présents dans la phrase, et son domaine.
     * Sans mot commun, il le dit : ressemblance de sens seulement. Aucune raison n’est inventée.
     */
    static String indicateur(String phrase, ProcesseurPaquet.Fiche f) {
        String domaine = f.domaine == null ? "" : " Domaine : " + f.domaine + ".";
        List<String> mots = motsDeclencheurs(phrase, f);
        if (mots.isEmpty()) return "Ressemblance de sens seulement." + domaine;
        return "Mots déclencheurs : " + String.join(", ", mots) + "." + domaine;
    }

    /** Mots de la fiche (déclencheurs) qui apparaissent aussi dans la phrase, sans accents ni casse, dans l’ordre des déclencheurs. */
    static List<String> motsDeclencheurs(String phrase, ProcesseurPaquet.Fiche f) {
        List<String> out = new ArrayList<>();
        if (phrase == null || f == null || f.declencheurs == null) return out;
        Set<String> dans = new HashSet<>();
        for (String m : mots(phrase)) dans.add(pli(m));
        Set<String> vus = new HashSet<>();
        for (String decl : f.declencheurs) {
            for (String m : mots(decl)) {
                String k = pli(m);
                if (dans.contains(k) && !VIDES.contains(k) && vus.add(k)) out.add(m);
            }
        }
        return out;
    }

    private static List<String> mots(String texte) {
        List<String> out = new ArrayList<>();
        if (texte == null) return out;
        for (String m : texte.split("[^\\p{L}\\p{N}]+")) if (m.length() >= 3) out.add(m);
        return out;
    }

    private static String pli(String mot) {
        return Normalizer.normalize(mot, Normalizer.Form.NFD).replaceAll("\\p{M}", "").toLowerCase(Locale.ROOT);
    }

    /**
     * Un geste de l’utilisateur : fiche (activer), null + aucune (none), null sans aucune (désactiver).
     * Écrit une ligne dans le carnet, puis recalcule l’apprentissage et redessine.
     */
    private static void geste(Session s, String phrase, String fiche, boolean aucune, String source) {
        MainActivity a = s.a;
        try {
            ChoixHolo.enregistrer(a, phrase, fiche, aucune, source);
        } catch (IOException e) {
            a.note("Choix non enregistré : " + e.getMessage(), "warn");
            return;
        }
        if (aucune) a.note("Enregistré : aucun hologramme pour cette phrase.", "info");
        else if (fiche != null) a.note("Hologramme activé pour cette phrase.", "info");
        else a.note("Choix retiré pour cette phrase.", "info");
        recalculer(s);
    }
}
