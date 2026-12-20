package io.github.initdv.lectura;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.OutputStreamWriter;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.time.Instant;

/**
 * Journal local du Cerveau : une ligne JSON par événement, dans le stockage privé de l’app, jamais dans Git.
 * Il contient le TEXTE analysé. Éteint par défaut : sans interrupteur allumé, rien n’est écrit.
 * JSON écrit à la main (pas d’org.json) pour que les contrôles hôte tournent sans Android.
 */
final class CerveauJournal {
    static final String SETTING = "cerveauJournal";
    static final boolean DEFAULT_ENABLED = false;
    static final String WARNING = "Le journal contient le texte analysé, en clair. Il reste sur ce téléphone : ne le partage qu’en connaissance de cause.";
    static final String NAME = "cerveau-journal.jsonl";

    private final File file;

    CerveauJournal(File dir) { file = new File(dir, NAME); }

    File file() { return file; }

    /** Ajoute une ligne si le journal est allumé. Renvoie false, sans rien écrire, sinon. */
    boolean append(boolean journalOn, String jsonLine) throws IOException {
        if (!journalOn) return false;
        if (jsonLine.indexOf('\n') >= 0 || jsonLine.indexOf('\r') >= 0) throw new IllegalArgumentException("Une ligne du journal ne contient pas de saut de ligne.");
        if (file.getParentFile() != null) file.getParentFile().mkdirs();
        try (Writer w = new OutputStreamWriter(new FileOutputStream(file, true), StandardCharsets.UTF_8)) {
            w.write(jsonLine);
            w.write('\n');
        }
        return true;
    }

    /** Contenu complet (vide si rien n’a été écrit). */
    String read() throws IOException {
        return file.isFile() ? new String(Files.readAllBytes(file.toPath()), StandardCharsets.UTF_8) : "";
    }

    /** Copie le journal vers dest (choisi par l’utilisateur). Renvoie false s’il n’existe pas. */
    boolean export(File dest) throws IOException {
        if (!file.isFile()) return false;
        Files.copy(file.toPath(), dest.toPath(), StandardCopyOption.REPLACE_EXISTING);
        return true;
    }

    void clear() { file.delete(); }

    /** Une ligne : date, nature, motif, versions réellement utilisées et, par phrase, top-3 et décision. */
    static String event(String kind, String reason, String atlasSha, String indexState, String modelSha,
                        String tokenizerVersion, String linesJson) {
        return event(kind, reason, atlasSha, indexState, modelSha, tokenizerVersion, linesJson, null);
    }

    /** Idem, avec le bloc des mesures (latences, mémoire, température, autocontrôle) si mesuresJson n’est pas null. */
    static String event(String kind, String reason, String atlasSha, String indexState, String modelSha,
                        String tokenizerVersion, String linesJson, String mesuresJson) {
        return "{\"date\":" + quote(Instant.now().toString())
            + ",\"nature\":" + quote(kind)
            + ",\"motif\":" + quote(reason)
            + ",\"atlas_sha256\":" + quote(atlasSha)
            + ",\"index_state\":" + quote(indexState)
            + ",\"model_sha256\":" + quote(modelSha)
            + ",\"tokenizer_version\":" + quote(tokenizerVersion)
            + ",\"phrases\":" + (linesJson == null ? "[]" : linesJson)
            + (mesuresJson == null ? "" : ",\"mesures\":" + mesuresJson)
            + "}";
    }

    /** Une phrase sans écart ni décompte connus (ancien format). */
    static String lineJson(int line, String text, String[] ids, double[] scores, String decision) {
        return lineJson(line, text, ids, scores, decision, Double.NaN, -1);
    }

    /**
     * Une phrase : numéro, texte, top-3 (identifiant, score à pleine précision), écart top1−top2 (null si inconnu),
     * nombre de fiches proches du top1 (null si inconnu) et décision. ids et scores ont la même taille.
     */
    static String lineJson(int line, String text, String[] ids, double[] scores, String decision, double gap, int nearTop1) {
        StringBuilder b = new StringBuilder("{\"ligne\":").append(line)
            .append(",\"texte\":").append(quote(text)).append(",\"top3\":[");
        for (int i = 0; i < ids.length && i < 3; i++) {
            if (i > 0) b.append(',');
            b.append("{\"id\":").append(quote(ids[i])).append(",\"score\":").append(CerveauMesure.num(scores[i])).append('}');
        }
        return b.append("],\"ecart_top1_top2\":").append(CerveauMesure.num(gap))
            .append(",\"near_top1_count\":").append(nearTop1 < 0 ? "null" : String.valueOf(nearTop1))
            .append(",\"decision\":").append(quote(decision)).append('}').toString();
    }

    /** Chaîne JSON échappée sur une seule ligne. */
    static String quote(String s) {
        if (s == null) return "null";
        StringBuilder b = new StringBuilder(s.length() + 2).append('"');
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            switch (c) {
                case '"': b.append("\\\""); break;
                case '\\': b.append("\\\\"); break;
                case '\n': b.append("\\n"); break;
                case '\r': b.append("\\r"); break;
                case '\t': b.append("\\t"); break;
                default:
                    if (c < 0x20) b.append(String.format(java.util.Locale.ROOT, "\\u%04x", (int) c));
                    else b.append(c);
            }
        }
        return b.append('"').toString();
    }
}
