package io.github.initdv.lectura;

/**
 * Détecteur émotionnel du pré-planificateur, fondé sur Mood (lexique et négations de l’application).
 * Une phrase est émotionnelle si Mood y trouve une émotion narrative (les postures d’enseignement ne comptent pas).
 * Côté Android seulement : Mood dépend du contexte Android, donc ce fichier n’est pas compilé sur la machine hôte.
 */
final class HoloMoodGate implements HoloPreplanner.Gate {
    private final Mood mood;

    HoloMoodGate(Mood mood) {
        this.mood = mood;
    }

    @Override
    public boolean emotional(String sentence) {
        for (Mood.Moment m : mood.textAnalysis(sentence).moments) {
            if (!m.denied && !m.emotion.isEmpty() && !HoloPreplanner.NON_GATING.contains(m.emotion)) return true;
        }
        return false;
    }
}
