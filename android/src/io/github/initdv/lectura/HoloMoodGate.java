package io.github.initdv.lectura;

/**
 * Détecteur émotionnel du pré-planificateur, fondé sur Mood (lexique et négations de l’application).
 * Règle « deux » (ref.py, EMO_RULE) : une phrase est émotionnelle si elle porte deux indices émotionnels,
 * ou un terme fort. Une nuance légère (un seul mot) ne bloque donc plus un passage technique.
 * Les postures d’enseignement (NON_GATING) ne comptent pas.
 * Un terme « fort » est un mot exact de la liste « forts » (Mood.Moment.fort), comme dans ref.py ;
 * les préfixes et les poids modifiés par intensité ou majuscules ne comptent pas.
 * Écarts restants avec ref.py (volontaires, côté application) : les moments niés ne comptent pas ici
 * (ref.py ne gère pas la négation), les émojis comptent (poids 1,2), et une expression de plusieurs mots
 * compte pour un seul indice (ref.py compte par mot).
 * Côté Android seulement : Mood dépend du contexte Android, donc ce fichier n’est pas compilé sur la machine hôte.
 */
final class HoloMoodGate implements HoloPreplanner.Gate {
    private final Mood mood;

    HoloMoodGate(Mood mood) {
        this.mood = mood;
    }

    @Override
    public boolean emotional(String sentence) {
        int hits = 0;
        for (Mood.Moment m : mood.textAnalysis(sentence).moments) {
            if (m.denied || m.emotion.isEmpty() || HoloPreplanner.NON_GATING.contains(m.emotion)) continue;
            if (m.fort) return true;
            hits++;
        }
        return hits >= 2;
    }
}
