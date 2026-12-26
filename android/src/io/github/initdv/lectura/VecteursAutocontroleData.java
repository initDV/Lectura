package io.github.initdv.lectura;

/**
 * Emplacement du fichier de référence de l’autocontrôle des vecteurs. Aucun texte ni vecteur n’est écrit ici :
 * le fichier est généré en CI à partir des 10 phrases publiques (fa50123, rôles query et passage), avec le même
 * modèle que l’APK, puis embarqué dans l’APK signée.
 */
final class VecteursAutocontroleData {
    static final String ASSET = "cerveau/autocontrole-e5.json";

    private VecteursAutocontroleData() {}
}
