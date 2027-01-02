package io.github.initdv.lectura;

import java.io.File;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Contrôle hôte (JVM, sans Android) du paquet Processeur.
 * - le paquet se lit : 650 fiches sur 10 domaines, toutes les empreintes vérifiées ;
 * - les 650 passages Java sont identiques, caractère pour caractère, à ceux du script Python indépendant ;
 * - un paquet altéré d’un octet est refusé ;
 * - la recherche sans accents trouve les fiches attendues.
 *
 * Usage : ProcesseurPaquetCheck paquet.zip passages-processeur.json
 */
public final class ProcesseurPaquetCheck {
    private static int echecs;

    private static void verifier(boolean condition, String libelle) {
        System.out.println((condition ? "OK   " : "ECHEC ") + libelle);
        if (!condition) echecs++;
    }

    public static void main(String[] args) throws Exception {
        byte[] zip = Files.readAllBytes(new File(args[0]).toPath());
        ProcesseurPaquet paquet = ProcesseurPaquet.lire(zip);
        List<ProcesseurPaquet.Fiche> fiches = paquet.fiches();
        verifier(fiches.size() == 650, "650 fiches lues (" + fiches.size() + ")");
        verifier(paquet.fiches().stream().map(f -> f.domaine).distinct().count() == 10, "10 domaines");
        // Chemin de l’application (ProcesseurPanel.chargerPaquet) : aucun domaine restreint, donc 650 fiches visibles.
        verifier(ProcesseurPaquet.DOMAINE_ACTIF == null, "domaine actif : aucun (toutes les fiches)");
        verifier(paquet.restreint(ProcesseurPaquet.DOMAINE_ACTIF).fiches().size() == 650, "chemin de l’application : 650 fiches (pas 100)");

        Object racine = MiniJson.parse(new String(Files.readAllBytes(new File(args[1]).toPath()), "UTF-8"));
        @SuppressWarnings("unchecked")
        List<Object> attendus = (List<Object>) racine;
        int identiques = 0;
        List<String> ecarts = new ArrayList<>();
        for (int i = 0; i < attendus.size(); i++) {
            @SuppressWarnings("unchecked")
            Map<String, Object> ligne = (Map<String, Object>) attendus.get(i);
            ProcesseurPaquet.Fiche f = fiches.get(i);
            if (f.id.equals(ligne.get("id")) && f.passage.equals(ligne.get("text"))) {
                identiques++;
            } else {
                ecarts.add(f.id);
            }
        }
        verifier(attendus.size() == 650 && identiques == 650, "passages identiques au script Python (" + identiques + "/650)");
        if (!ecarts.isEmpty()) System.out.println("      écarts : " + ecarts);

        byte[] altere = zip.clone();
        altere[altere.length / 2] ^= 1;
        boolean refuse = false;
        try {
            ProcesseurPaquet.lire(altere);
        } catch (java.io.IOException e) {
            refuse = true;
        }
        verifier(refuse, "paquet altéré d’un octet : refusé");

        verifier(paquet.chercher("cache").size() >= 3, "recherche « cache » : au moins 3 fiches");
        verifier(paquet.chercher("ALU").size() >= 1 && paquet.chercher("alu").size() == paquet.chercher("ALU").size(),
            "recherche insensible à la casse");
        verifier(paquet.chercher("cpu-013").size() == 1 && paquet.chercher("cpu-013").get(0).id.equals("cpu-013-alu-addition"),
            "recherche par identifiant");
        verifier(paquet.chercher("").size() == 650, "recherche vide : toutes les fiches");
        verifier(paquet.chercher("ALU").stream().allMatch(f -> f.passage.length() > 0), "passages non vides");

        System.out.println(echecs == 0 ? "PASSAGES : tous les contrôles passent." : "ECHECS : " + echecs);
        if (echecs != 0) throw new IllegalStateException(echecs + " contrôle(s) en échec");
    }
}
