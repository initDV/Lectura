package io.github.initdv.lectura;

import java.io.File;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Random;

/**
 * Contrôles hôte (sans Android) des choix par phrase et du perceptron local :
 * découpe, persistance après redémarrage, correction + rejeu = apprentissage propre, « none » appris,
 * proposition sans geste = aucun apprentissage, jeu de test exclu, désactivation = pas d’étiquette.
 */
public final class ApprentissageCheck {
    private static final List<String> ECHECS = new ArrayList<>();
    private static int ok;

    private static void require(boolean condition, String message) {
        if (condition) {
            ok++;
        } else {
            ECHECS.add(message);
            System.out.println("ECHEC : " + message);
        }
    }

    public static void main(String[] args) throws Exception {
        decoupe();
        perceptron();
        carnet();
        System.out.println("OK : " + ok + " contrôles réussis, " + ECHECS.size() + " échec(s).");
        if (!ECHECS.isEmpty()) System.exit(1);
    }

    private static void decoupe() {
        List<int[]> p = ApprentissageChoix.phrases("Bonjour. Ça va ? Oui!\nLe 3.5 kg, ok…  ");
        List<String> t = new ArrayList<>();
        String texte = "Bonjour. Ça va ? Oui!\nLe 3.5 kg, ok…  ";
        for (int[] b : p) t.add(texte.substring(b[0], b[1]));
        require(t.equals(Arrays.asList("Bonjour.", "Ça va ?", "Oui!", "Le 3.5 kg, ok…")), "découpe en phrases : " + t);
    }

    /** Vecteurs unitaires déterministes ; la carte 1 est proche de la requête (cosinus positif). */
    private static float[][] vecteurs(float[] requete) {
        Random r = new Random(42);
        float[][] v = new float[6][PersonalRanker.DIMENSION];
        for (int i = 0; i < v.length; i++) {
            for (int k = 0; k < PersonalRanker.DIMENSION; k++) v[i][k] = (float) r.nextGaussian();
            normaliser(v[i]);
        }
        System.arraycopy(requete, 0, v[3], 0, requete.length);
        normaliser(v[3]);
        for (int k = 0; k < PersonalRanker.DIMENSION; k++) v[1][k] = 0.9f * requete[k] + 0.1f * v[1][k];
        normaliser(v[1]);
        return v;
    }

    private static void normaliser(float[] x) {
        double s = 0;
        for (float f : x) s += (double) f * f;
        float n = (float) Math.sqrt(s);
        for (int k = 0; k < x.length; k++) x[k] /= n;
    }

    private static String[] ids() {
        return new String[] {"f0", "f1", "f2", "f3", "f4", "f5"};
    }

    private static void perceptron() {
        Random r = new Random(7);
        float[] q = new float[PersonalRanker.DIMENSION];
        for (int k = 0; k < q.length; k++) q[k] = (float) r.nextGaussian();
        normaliser(q);
        float[][] v = vecteurs(q);
        String[] ids = ids();

        PersonalRanker base = new PersonalRanker();
        require(base.proposer(q, v, ids, 6).get(0).id.equals("f3"), "classement d’origine : la fiche la plus proche est en tête");

        // Une proposition affichée sans geste n’apprend rien.
        float[] avant = base.instantane();
        base.proposer(q, v, ids, 5);
        base.predit(q, v, ids);
        require(Arrays.equals(avant, base.instantane()), "proposer ne modifie pas l’état appris");

        // Activation humaine : la fiche choisie passe en tête.
        PersonalRanker appris = new PersonalRanker();
        appris.apprendre(q, v, ids, "f1");
        require(appris.proposer(q, v, ids, 1).get(0).id.equals("f1"), "une activation apprise remonte la fiche en tête");

        // « none » appris : la classe none finit par battre les fiches.
        PersonalRanker sansAucune = new PersonalRanker();
        int tours = 0;
        while (!sansAucune.predit(q, v, ids).equals(PersonalRanker.NONE) && tours < 20) {
            sansAucune.apprendre(q, v, ids, null);
            tours++;
        }
        require(sansAucune.predit(q, v, ids).equals(PersonalRanker.NONE), "« none » est appris (classe none gagne après " + tours + " tours)");

        // Aucune sélection automatique : sans étiquette, la prédiction reste le classement d’origine.
        require(new PersonalRanker().predit(q, v, ids).equals("f3"), "sans apprentissage, aucune sélection imposée");

        // Correction + rejeu = apprentissage propre (même état exact).
        List<PersonalRanker.Exemple> corrige = new ArrayList<>();
        corrige.add(new PersonalRanker.Exemple(q, "f1"));
        PersonalRanker rejoue = new PersonalRanker();
        rejoue.rejouer(corrige, v, ids);
        PersonalRanker propre = new PersonalRanker();
        propre.apprendre(q, v, ids, "f1");
        require(Arrays.equals(rejoue.instantane(), propre.instantane()), "rejeu déterministe = apprentissage propre");
    }

    private static void carnet() throws Exception {
        File dir = Files.createTempDirectory("apprentissage").toFile();
        File fichier = new File(dir, "carnet-hologrammes.jsonl");
        CarnetHolo c = new CarnetHolo(fichier);

        // Phrase du jeu de test (SHA-256) : jamais une étiquette d’entraînement.
        String test = null;
        for (int i = 0; i < 10000 && test == null; i++) {
            String candidate = "Phrase d’essai numéro " + i + ".";
            if (CarnetHolo.estTest(candidate)) test = candidate;
        }
        require(test != null, "une phrase du jeu de test a été trouvée");
        String entrainement = "Une phrase d’entraînement.";

        c.ajouter(CarnetHolo.nouveau(entrainement, new ArrayList<String>(), "p", "f1", false, "choose"));
        c.ajouter(CarnetHolo.nouveau(test, new ArrayList<String>(), "p", "f2", false, "choose"));
        // Une phrase corrigée : aucune, puis désactivée, puis une autre fiche.
        String corrigee = "Une phrase corrigée.";
        c.ajouter(CarnetHolo.nouveau(corrigee, new ArrayList<String>(), "p", null, true, "none"));
        c.ajouter(CarnetHolo.nouveau(corrigee, new ArrayList<String>(), "p", null, false, "choose"));
        c.ajouter(CarnetHolo.nouveau(corrigee, new ArrayList<String>(), "p", "f4", false, "search"));
        // Une phrase désactivée sans nouvelle activation : aucune étiquette.
        String desactivee = "Une phrase désactivée.";
        c.ajouter(CarnetHolo.nouveau(desactivee, new ArrayList<String>(), "p", "f5", false, "choose"));
        c.ajouter(CarnetHolo.nouveau(desactivee, new ArrayList<String>(), "p", null, false, "choose"));

        // Persistance après redémarrage : relire le fichier donne les mêmes étiquettes.
        List<ApprentissageChoix.Etiquette> avant = ApprentissageChoix.etiquettes(c.lire());
        List<ApprentissageChoix.Etiquette> apres = ApprentissageChoix.etiquettes(new CarnetHolo(fichier).lire());
        require(avant.size() == apres.size(), "persistance : même nombre d’étiquettes après relecture");
        require(apres.size() == 2, "étiquettes : activation + corrigée seulement (" + apres.size() + ")");
        require(!containsPhrase(apres, test), "jeu de test exclu de l’entraînement");
        require(!containsPhrase(apres, desactivee), "désactivation : aucune étiquette");
        for (ApprentissageChoix.Etiquette e : apres) {
            if (e.phrase.equals(corrigee)) require("f4".equals(e.fiche), "correction : la dernière fiche remplace « none »");
        }
        Map<String, CarnetHolo.Choix> derniers = ApprentissageChoix.derniers(c.lire());
        require("f4".equals(ApprentissageChoix.fichePour(derniers, corrigee)), "état affiché : fiche corrigée");
        require(ApprentissageChoix.fichePour(derniers, desactivee) == null, "état affiché : désactivée = aucun choix");
        require(!ApprentissageChoix.aucunePour(derniers, corrigee), "état affiché : la correction n’est plus « aucune »");

        // Désactivation d’un choix enregistré : retiré de l’entraînement, rejeu propre.
        c.ajouter(CarnetHolo.nouveau(entrainement, new ArrayList<String>(), "p", null, false, "choose"));
        List<ApprentissageChoix.Etiquette> sans = ApprentissageChoix.etiquettes(c.lire());
        require(!containsPhrase(sans, entrainement), "désactiver un choix le retire de l’entraînement");
    }

    private static boolean containsPhrase(List<ApprentissageChoix.Etiquette> liste, String phrase) {
        for (ApprentissageChoix.Etiquette e : liste) if (e.phrase.equals(phrase)) return true;
        return false;
    }
}
