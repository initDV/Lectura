package io.github.initdv.lectura;

import java.io.BufferedInputStream;
import java.io.BufferedOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * Moteur du Processeur sur le téléphone : encodeur MiniLM (Java), un vecteur par fiche (650), classement cosinus.
 * Les vecteurs sont gardés dans un cache ; toute différence de modèle, de tokenizer, de paquet ou de format
 * l’invalide et le recalcule (rien n’est réutilisé à tort).
 *
 * La composition du texte de requête suit LocalCerveauEngine.propose (Cerveau 2f34172).
 */
final class ProcesseurMoteur implements AutoCloseable {
    static final int TOP = 5;
    static final int DIMENSION = 384;
    static final String FORMAT = "processeur-passage-v1";

    private final ProcesseurPaquet paquet;
    private final MiniLmEncoder encodeur;
    private final float[][] vecteurs;
    private final boolean recalcule;

    private ProcesseurMoteur(ProcesseurPaquet paquet, MiniLmEncoder encodeur, float[][] vecteurs, boolean recalcule) {
        this.paquet = paquet;
        this.encodeur = encodeur;
        this.vecteurs = vecteurs;
        this.recalcule = recalcule;
    }

    /** Reçoit l’avancement du calcul des vecteurs : fiches faites sur le total. */
    interface Progres {
        void avance(int fait, int total);
    }

    /**
     * Ouvre le moteur : vérifie le modèle et le tokenizer, puis charge les vecteurs du cache ou les recalcule.
     * Peut prendre plusieurs minutes la première fois (650 passages).
     */
    static ProcesseurMoteur ouvrir(ProcesseurPaquet paquet, ProcesseurModele modele) throws Exception {
        return ouvrir(paquet, modele, null);
    }

    static ProcesseurMoteur ouvrir(ProcesseurPaquet paquet, ProcesseurModele modele, Progres progres) throws Exception {
        modele.verifier();
        Tokenizer tokenizer = Tokenizer.load(modele.tokenizer());
        MiniLmEncoder encodeur = new MiniLmEncoder(new OrtLocal(), modele.model(), tokenizer, 2);
        try {
            int n = paquet.fiches().size();
            String cle = cle(paquet);
            float[][] vecteurs = lireCache(modele.cache(), cle, n);
            boolean recalcule = vecteurs == null;
            if (vecteurs == null) {
                vecteurs = new float[n][];
                for (int i = 0; i < n; i++) {
                    vecteurs[i] = encodeur.embed(paquet.fiches().get(i).passage);
                    if (progres != null) progres.avance(i + 1, n);
                }
                ecrireCache(modele.cache(), cle, vecteurs);
            }
            return new ProcesseurMoteur(paquet, encodeur, vecteurs, recalcule);
        } catch (Exception e) {
            encodeur.close();
            throw e;
        }
    }

    /** Vrai si les vecteurs ont été recalculés à cette ouverture (cache absent ou invalidé). */
    boolean recalcule() {
        return recalcule;
    }

    /** Les {@link #TOP} fiches les plus proches de la phrase, du meilleur au moins bon. Aucune n’est choisie. */
    List<ProcesseurPaquet.Fiche> proposer(String avant, String phrase, String apres) throws Exception {
        float[] q = encodeur.embed(contexte(avant, phrase, apres));
        final double[] scores = new double[vecteurs.length];
        Integer[] ordre = new Integer[vecteurs.length];
        for (int i = 0; i < vecteurs.length; i++) {
            double s = 0;
            for (int j = 0; j < DIMENSION; j++) s += (double) q[j] * vecteurs[i][j];
            scores[i] = s;
            ordre[i] = i;
        }
        Arrays.sort(ordre, (x, y) -> scores[x] != scores[y] ? Double.compare(scores[y], scores[x]) : Integer.compare(x, y));
        List<ProcesseurPaquet.Fiche> out = new ArrayList<>();
        for (int k = 0; k < Math.min(TOP, ordre.length); k++) out.add(paquet.fiches().get(ordre[k]));
        return out;
    }

    /** Requête (384 dimensions) d’une phrase seule : le même contexte que partout, pour que choix et classement concordent. */
    float[] requete(String phrase) throws Exception {
        return encodeur.embed(contexte("", phrase, ""));
    }

    /** Vecteurs des fiches, dans l’ordre du paquet (lecture seule). */
    float[][] vecteurs() {
        return vecteurs;
    }

    static String contexte(String avant, String phrase, String apres) {
        StringBuilder b = new StringBuilder();
        if (!avant.trim().isEmpty()) b.append("Contexte précédent: ").append(avant).append('\n');
        b.append("Phrase: ").append(phrase);
        if (!apres.trim().isEmpty()) b.append('\n').append("Contexte suivant: ").append(apres);
        return b.toString();
    }

    /** Empreintes qui décident de la validité des vecteurs : format, Atlas, modèle, tokenizer, dimension, textes. */
    static String cle(ProcesseurPaquet paquet) throws IOException {
        StringBuilder passages = new StringBuilder();
        for (ProcesseurPaquet.Fiche f : paquet.fiches()) passages.append(f.passage).append('\n');
        String empreinte = ProcesseurPaquet.sha256(passages.toString().getBytes(StandardCharsets.UTF_8));
        return FORMAT + "|" + ProcesseurPaquet.ATLAS_SHA256 + "|" + ProcesseurModele.MODEL_SHA256 + "|"
            + ProcesseurModele.TOKENIZER_SHA256 + "|" + DIMENSION + "|" + empreinte;
    }

    static float[][] lireCache(File fichier, String cle, int n) {
        if (!fichier.isFile()) return null;
        try (DataInputStream in = new DataInputStream(new BufferedInputStream(new FileInputStream(fichier)))) {
            if (!cle.equals(in.readUTF()) || in.readInt() != n) return null;
            float[][] v = new float[n][DIMENSION];
            for (float[] x : v) {
                for (int j = 0; j < DIMENSION; j++) x[j] = in.readFloat();
            }
            return v;
        } catch (IOException | RuntimeException e) {
            return null;
        }
    }

    static void ecrireCache(File fichier, String cle, float[][] v) throws IOException {
        File parent = fichier.getParentFile();
        if (parent != null) parent.mkdirs();
        File part = new File(fichier.getPath() + ".part");
        try (DataOutputStream out = new DataOutputStream(new BufferedOutputStream(new FileOutputStream(part)))) {
            out.writeUTF(cle);
            out.writeInt(v.length);
            for (float[] x : v) {
                for (float y : x) out.writeFloat(y);
            }
        }
        Files.move(part.toPath(), fichier.toPath(), StandardCopyOption.REPLACE_EXISTING);
    }

    @Override
    public void close() {
        encodeur.close();
    }
}
