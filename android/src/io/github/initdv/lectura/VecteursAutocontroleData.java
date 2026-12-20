package io.github.initdv.lectura;

/**
 * Textes de l’autocontrôle des vecteurs (phrases inventées, sans donnée personnelle), encodés en « passage: ».
 * VECTEURS reste vide tant que les vecteurs produits sur PC ne sont pas fournis : le Cerveau refuse alors de s’activer.
 * Format attendu des vecteurs : un tableau de 384 nombres par texte, même ordre, modèle int8 épinglé, normalisés L2.
 */
final class VecteursAutocontroleData {
    static final String[] TEXTES = {
        "Le processeur exécute les instructions une à une, dans l’ordre du programme.",
        "Une mémoire cache garde les données récentes près du cœur de calcul.",
        "Le réseau local relie l’ordinateur, le routeur et l’imprimante.",
        "En 1789, la Révolution française abolit les privilèges féodaux.",
        "La photosynthèse transforme la lumière en énergie chimique.",
        "Le tableau compare trois méthodes de tri sur mille nombres.",
        "Le fleuve Niger traverse le Mali avant de rejoindre le golfe de Guinée.",
        "Les cellules musculaires se contractent lorsqu’un signal nerveux arrive.",
        "Le budget 2024 prévoit une hausse de 3,5 % des dépenses d’éducation.",
        "Un transistor amplifie ou commute un signal électrique.",
        "La lecture à voix haute aide à repérer les phrases mal construites.",
        "Le volcan a provoqué une éruption de cendres pendant trois jours.",
        "Les plantes absorbent l’eau par leurs racines et la transportent jusqu’aux feuilles.",
        "Avant de partir, vérifie que la porte est bien fermée à clé.",
        "Le théorème de Pythagore relie les côtés d’un triangle rectangle.",
        "La bibliothèque municipale ouvre ses portes le samedi, de 9 h à 18 h.",
        "Un compilateur traduit le code source en instructions machine.",
        "Les oiseaux migrateurs suivent des routes qu’ils apprennent parfois en volant.",
        "Le commerce maritime s’est développé avec les grandes découvertes.",
        "La saison des pluies arrive en juin dans le Sahel.",
    };

    static final float[][] VECTEURS = new float[0][];

    private VecteursAutocontroleData() {}
}
