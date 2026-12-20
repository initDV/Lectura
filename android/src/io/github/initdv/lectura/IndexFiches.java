package io.github.initdv.lectura;

import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Index des fiches (cerveau-atlas-index-v2) : un vecteur passage par fiche, embarqué dans l’APK avec son empreinte.
 * Refusé (rien n’est utilisé) si le format, la représentation, l’empreinte Atlas, le modèle ou le tokenizer diffèrent.
 * Pur Java : testé sur l’hôte.
 */
final class IndexFiches {
    static final String ASSET = "cerveau/cerveau-atlas-index.json";
    static final String FORMAT = "cerveau-atlas-index-v2";
    static final String REPRESENTATION = "titre_declencheurs_description";
    /** Empreinte du contenu Atlas v0.7.5 (dix ZIP, règle slug/nom, packs-index.json à plat). */
    static final String ATLAS_SHA256 = "b70974e75e01691a0ae667e283d73665d3df07e0205795fd8df5a9c1d6c1d27e";
    /** Valeur écrite par l’index Python (E5OnnxEncoder.TOKENIZER_REVISION). Différente du commit de téléchargement 6a0d452. */
    static final String TOKENIZER_VERSION = "ffdcc22a9a5c973ef0470385cef91e1ecb461d9f";

    final String[] ids;
    final String[] titres;
    final float[][] vecteurs;

    private IndexFiches(String[] ids, String[] titres, float[][] vecteurs) {
        this.ids = ids;
        this.titres = titres;
        this.vecteurs = vecteurs;
    }

    int taille() {
        return ids.length;
    }

    /** Classe la requête (vecteur normalisé de dimension 384) contre toutes les fiches. */
    Top3.Result rang(float[] requete) {
        return Top3.rank(requete, vecteurs, ids);
    }

    /** Lit l’index. Lève IllegalArgumentException si une empreinte diffère ou si le contenu est altéré. */
    static IndexFiches lire(String json, String modeleSha, String tokenizerSha) {
        Object racine = MiniJson.parse(json);
        if (!(racine instanceof Map)) throw new IllegalArgumentException("index : objet attendu");
        Map<?, ?> o = (Map<?, ?>) racine;
        verifie(o, "format", FORMAT);
        verifie(o, "representation", REPRESENTATION);
        verifie(o, "atlas_sha256", ATLAS_SHA256);
        verifie(o, "model_sha256", modeleSha);
        verifie(o, "tokenizer_sha256", tokenizerSha);
        verifie(o, "tokenizer_version", TOKENIZER_VERSION);
        Object cartes = o.get("cards");
        if (!(cartes instanceof List) || ((List<?>) cartes).isEmpty()) throw new IllegalArgumentException("index : aucune fiche");
        List<?> liste = (List<?>) cartes;
        int n = liste.size();
        String[] ids = new String[n], titres = new String[n];
        float[][] vecteurs = new float[n][];
        Set<String> vus = new HashSet<>();
        for (int i = 0; i < n; i++) {
            if (!(liste.get(i) instanceof Map)) throw new IllegalArgumentException("index : fiche " + (i + 1) + " invalide");
            Map<?, ?> c = (Map<?, ?>) liste.get(i);
            Object id = c.get("id"), titre = c.get("title"), vecteur = c.get("vector");
            if (!(id instanceof String) || !(titre instanceof String) || !(vecteur instanceof List)) {
                throw new IllegalArgumentException("index : champs de la fiche " + (i + 1));
            }
            if (!vus.add((String) id)) throw new IllegalArgumentException("index : fiche dupliquée " + id);
            List<?> valeurs = (List<?>) vecteur;
            if (valeurs.size() != VecteursAutocontrole.DIMENSIONS) {
                throw new IllegalArgumentException("index : dimension " + valeurs.size() + " au lieu de " + VecteursAutocontrole.DIMENSIONS);
            }
            float[] v = new float[valeurs.size()];
            for (int k = 0; k < v.length; k++) {
                if (!(valeurs.get(k) instanceof Double)) throw new IllegalArgumentException("index : nombre attendu");
                v[k] = ((Double) valeurs.get(k)).floatValue();
            }
            ids[i] = (String) id;
            titres[i] = (String) titre;
            vecteurs[i] = v;
        }
        return new IndexFiches(ids, titres, vecteurs);
    }

    /** Titre d’une fiche par identifiant ; vide si inconnu. */
    String titre(String id) {
        for (int i = 0; i < ids.length; i++) if (ids[i].equals(id)) return titres[i];
        return "";
    }

    /** Phrase d’essai : espaces réduits. Null si vide ou absente : rien n’est encodé ni journalisé. */
    static String phraseEssai(String saisie) {
        if (saisie == null) return null;
        String s = saisie.replaceAll("\\s+", " ").trim();
        return s.isEmpty() ? null : s;
    }

    private static void verifie(Map<?, ?> o, String champ, String attendu) {
        Object valeur = o.get(champ);
        if (attendu == null || !attendu.equals(valeur)) {
            throw new IllegalArgumentException("index invalidé : " + champ + " différent de l’empreinte épinglée");
        }
    }
}
