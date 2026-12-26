package io.github.initdv.lectura;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/**
 * Contrôle hôte du carnet des hologrammes (CarnetHolo) : normalisation, empreintes, jeu de test, mémoire globale,
 * un seul hologramme par intervalle, découpage, export, lignes altérées. Aucun Android.
 */
public final class CarnetHoloCheck {
    private static int echecs = 0;

    private static void require(boolean ok, String message) {
        System.out.println((ok ? "OK    " : "ECHEC ") + message);
        if (!ok) echecs++;
    }

    public static void main(String[] args) throws Exception {
        // Normalisation et empreintes.
        require(CarnetHolo.normaliser("  Le   Chat\n\tdort  ").equals("le chat dort"), "normalisation : espaces réduits, minuscules");
        require(CarnetHolo.normaliser("Été").equals("été"), "normalisation : accents conservés (NFC)");
        require(CarnetHolo.normaliser("e\u0301te").equals("\u00e9te"), "normalisation : forme NFC (e + accent combinant = é)");
        require(CarnetHolo.sha256("abc").equals("ba7816bf8f01cfea414140de5dae2223b00361a396177a9cb410ff61f20015ad"),
            "SHA-256 : vecteur de test « abc »");
        require(CarnetHolo.cle("Le chat", Arrays.asList("Oui")).equals(CarnetHolo.cle("  le  CHAT ", Arrays.asList(" oui "))),
            "clé : insensible à la casse et aux espaces");
        require(!CarnetHolo.cle("Le chat", Arrays.asList("Oui")).equals(CarnetHolo.cle("Le chat", Arrays.asList("Non"))),
            "clé : des voisines différentes donnent une autre clé");
        require(CarnetHolo.cle("Le chat", Collections.<String>emptyList()).equals(CarnetHolo.cle("Le chat", null)),
            "clé : voisines absentes = voisines vides");

        // Jeu de test : répartition déterministe, environ 20 %.
        int test = 0;
        for (int i = 0; i < 10000; i++) if (CarnetHolo.estTest("phrase numéro " + i)) test++;
        require(test > 1700 && test < 2300, "jeu de test : environ 20 % sur 10000 phrases (" + test + ")");
        require(CarnetHolo.estTest("phrase numéro 7") == CarnetHolo.estTest("  Phrase  NUMÉRO 7 "),
            "jeu de test : fixé par la phrase normalisée");

        File dir = Files.createTempDirectory("carnet-holo").toFile();
        CarnetHolo carnet = new CarnetHolo(new File(dir, CarnetHolo.NAME));
        List<String> voisines = Arrays.asList("Avant.", "Après.");

        // Carnet vide.
        require(carnet.preselection("Une phrase", voisines) == null, "mémoire : carnet vide, aucune présélection");
        require(carnet.lire().isEmpty(), "carnet : vide à la création");

        // Mémoire globale : deux projets, même phrase et mêmes voisines.
        carnet.ajouter(CarnetHolo.nouveau("Le processeur calcule.", voisines, "Projet A", "cpu-001", false));
        carnet.ajouter(CarnetHolo.nouveau("le  processeur calcule.", voisines, "Projet B", "cpu-002", false));
        CarnetHolo.Choix p = carnet.preselection("Le processeur calcule.", voisines);
        require(p != null && "cpu-002".equals(p.fiche), "mémoire : le dernier choix gagne");
        require(p != null && "Projet B".equals(p.projet), "mémoire : projet d’origine du dernier choix noté");
        require(carnet.historique("Le processeur calcule.", voisines).size() == 2, "mémoire : historique conservé (2 lignes)");
        require(carnet.preselection("Le processeur calcule.", Arrays.asList("Autre")) == null,
            "mémoire : autres voisines = pas de présélection");

        // Aucune illustration.
        carnet.ajouter(CarnetHolo.nouveau("Phrase sans image.", Collections.<String>emptyList(), "Projet A", null, true));
        CarnetHolo.Choix sans = carnet.preselection("Phrase sans image.", Collections.<String>emptyList());
        require(sans != null && sans.aucune && sans.fiche == null, "aucune illustration : enregistrée comme choix");

        // Origine du choix : « search » pour une fiche trouvée par recherche, relue après redémarrage.
        carnet.ajouter(CarnetHolo.nouveau("Recherche de phrase.", Collections.<String>emptyList(), "Projet A", "cpu-003", false, CarnetHolo.SOURCE_RECHERCHE));
        CarnetHolo.Choix trouve = carnet.preselection("Recherche de phrase.", Collections.<String>emptyList());
        require(trouve != null && CarnetHolo.SOURCE_RECHERCHE.equals(trouve.source), "source : « search » relue dans le carnet");
        require(CarnetHolo.depuisLigne("{\"date\":\"2026-01-01T00:00:00Z\",\"phrase\":\"Ancienne ligne.\",\"cle\":\""
            + CarnetHolo.cle("Ancienne ligne.", Collections.<String>emptyList()) + "\",\"voisines\":[],\"projet\":\"\",\"fiche\":\"cpu-001\",\"aucune\":false}").source.equals(CarnetHolo.SOURCE_CHOIX),
            "source : ancienne ligne sans champ = « choose »");

        // Jeu de test : tout ce qui est au jeu de test est dans l’export de test, rien d’autre.
        int attendus = 0;
        for (CarnetHolo.Choix c : carnet.lire()) if (c.test) attendus++;
        require(carnet.jeuDeTest().size() == attendus, "jeu de test : même répartition que le hash");

        // Lignes altérées : ignorées, jamais effacées.
        java.io.FileOutputStream out = new java.io.FileOutputStream(carnet.fichier(), true);
        out.write("ceci n’est pas du JSON\n".getBytes(StandardCharsets.UTF_8));
        out.close();
        int avant = carnet.lire().size();
        require(avant == 4, "lignes altérées : ignorées à la lecture (" + avant + " choix lus, 4 attendus)");
        String contenu = new String(Files.readAllBytes(carnet.fichier().toPath()), StandardCharsets.UTF_8);
        require(contenu.contains("ceci n’est pas du JSON"), "lignes altérées : le fichier n’est pas réécrit");

        // Phrase avec guillemets, retour à la ligne et accents : écrite sur une ligne, relue à l’identique.
        String difficile = "Il dit « bonjour »\net s’en va.";
        carnet.ajouter(CarnetHolo.nouveau(difficile, Collections.<String>emptyList(), "Projet \"C\"", "cpu-009", false));
        CarnetHolo.Choix relu = carnet.preselection(difficile, Collections.<String>emptyList());
        require(relu != null && difficile.equals(relu.phrase) && relu.cle.equals(CarnetHolo.cle(difficile, null)),
            "JSON : phrase difficile relue à l’identique, clé identique");
        require(relu != null && "Projet \"C\"".equals(relu.projet), "JSON : guillemets dans le projet");

        // Un seul hologramme par intervalle.
        Map<Integer, String> plan = new TreeMap<>();
        plan = CarnetHolo.assigner(plan, 0, "cpu-001");
        plan = CarnetHolo.assigner(plan, 0, "cpu-002");
        require(plan.size() == 1 && "cpu-002".equals(plan.get(0)), "un seul hologramme par intervalle : le second remplace le premier");
        plan = CarnetHolo.assigner(plan, 1, "cpu-003");
        plan = CarnetHolo.assigner(plan, 0, null);
        require(plan.size() == 1 && plan.containsKey(1), "un seul hologramme : retirer l’intervalle 0 garde l’intervalle 1");

        // Découpage d’un segment sur demande.
        List<long[]> bornes = new ArrayList<>();
        bornes.add(new long[] {0, 1000});
        bornes.add(new long[] {1000, 3000});
        List<long[]> coupe = CarnetHolo.decouper(bornes, 1, 1500);
        require(coupe.size() == 3 && coupe.get(1)[0] == 1000 && coupe.get(1)[1] == 1500 && coupe.get(2)[1] == 3000,
            "découpage : le segment 1 devient deux segments 1000–1500 et 1500–3000");
        require(bornes.size() == 2 && bornes.get(1)[1] == 3000, "découpage : la liste d’origine n’est pas modifiée");
        boolean refuse = false;
        try {
            CarnetHolo.decouper(bornes, 0, 1000);
        } catch (IllegalArgumentException e) {
            refuse = true;
        }
        require(refuse, "découpage : refusé aux bornes");

        // Libellés de durée.
        require("durée réelle".equals(CarnetHolo.libelleDuree(true)) && "durée estimée".equals(CarnetHolo.libelleDuree(false)),
            "frise : libellé « durée réelle » si mesurée, « durée estimée » sinon");

        // Export : copie identique, explicite.
        File copie = new File(dir, "export.jsonl");
        require(carnet.exporter(copie) && Arrays.equals(Files.readAllBytes(copie.toPath()), Files.readAllBytes(carnet.fichier().toPath())),
            "export : copie identique au carnet");

        System.out.println(echecs == 0 ? "OK    carnet des hologrammes : tous les contrôles passent"
            : "ECHEC carnet des hologrammes : " + echecs + " contrôle(s) en échec");
        if (echecs > 0) System.exit(1);
    }
}
