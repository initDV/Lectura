package io.github.initdv.lectura;

/**
 * Détecteur émotionnel du pré-planificateur, fondé sur Mood (lexique et négations de l’application).
 * Règle « deux » (ref.py, EMO_RULE) : une phrase est émotionnelle si elle porte deux indices émotionnels,
 * ou un terme fort. Une nuance légère (un seul mot) ne bloque donc plus un passage technique.
 * Les postures d’enseignement (NON_GATING) ne comptent pas.
 * Écart connu avec ref.py : ici, un terme « fort » est tout indice de poids 1,6 (y compris les préfixes
 * marqués « forts »), alors que ref.py ne retient que les mots exacts marqués « forts ».
 * Côté Android seulement : Mood dépend du contexte Android, donc ce fichier n’est pas compilé sur la machine hôte.
 */
final class HoloMoodGate implements HoloPreplanner.Gate {
    /** Poids d’un terme « fort » dans le lexique (Mood : mots 1,0 ; forts 1,6). */
    static final double STRONG_WEIGHT = 1.6;
    private final Mood mood;

    HoloMoodGate(Mood mood) {
        this.mood = mood;
    }

    @Override
    public boolean emotional(String sentence) {
        int hits = 0;
        for (Mood.Moment m : mood.textAnalysis(sentence).moments) {
            if (m.denied || m.emotion.isEmpty() || HoloPreplanner.NON_GATING.contains(m.emotion)) continue;
            if (m.weight >= STRONG_WEIGHT) return true;
            hits++;
        }
        return hits >= 2;
    }
}
