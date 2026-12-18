#pragma once

// Sous-titres SRT et VTT, sans Qt. Reprend l’import et l’export d’Android (Script.java) :
// mêmes expressions de temps, mêmes règles de texte, même format de sortie.

#include <string>
#include <vector>

namespace lectura::subtitles {

struct Cue {
    std::string text;
    long long from = 0;  // millisecondes
    long long to = 0;
};

// Lit un fichier .srt ou .vtt. Les lignes de temps sont cherchées dans chaque bloc séparé par une ligne vide.
// Le texte d’un bloc est la suite de ses lignes, balises HTML retirées, espaces réduits.
// Lève std::runtime_error si aucun sous-titre n’est lisible.
std::vector<Cue> parse(const std::string &input);

// Une réplique est parlée si elle ne commence ni par « $ » ni par « # » (lignes de terminal, non prononcées).
bool spoken(const std::string &text);

// Écrit SRT (numéroté) ou VTT (en-tête WEBVTT, point décimal). Seules les répliques parlées sont écrites.
// Sortie identique à Android : pas de saut de ligne final superflu.
std::string format(const std::vector<Cue> &cues, bool vtt);

// Texte du projet : une réplique par ligne, dans l’ordre des temps.
std::string projectText(const std::vector<Cue> &cues);

}  // namespace lectura::subtitles
