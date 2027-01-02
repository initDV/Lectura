// Cœur sans Qt des choix par phrase (port du code Android : PersonalRanker, ApprentissageChoix, CarnetHolo).
// Pure logique : SHA-256, clé et jeu de test, découpe en phrases, perceptron par paires, étiquettes.
// La normalisation Unicode (NFC, minuscules), le fichier du carnet et l’encodeur MiniLM sont dans la couche Qt.
#pragma once

#include <cstddef>
#include <cstdint>
#include <map>
#include <optional>
#include <string>
#include <vector>

namespace lectura::processeur {

constexpr std::size_t kDimension = 384;
constexpr float kRate = 0.25f;
constexpr int kTestPercent = 20;

using Vec = std::vector<float>;

// SHA-256 en hexadécimal minuscules, entrée = octets UTF-8.
std::string sha256Hex(const std::string &bytes);

// Espaces au sens de Java (Character.isWhitespace), pour la découpe.
bool isJavaWhitespace(char32_t c);

// Clé de mémoire : phrase normalisée + voisines normalisées, séparées par U+001F et U+001E, puis SHA-256.
std::string cle(const std::string &phraseNormalisee, const std::vector<std::string> &voisinesNormalisees);

// Jeu de test : vrai pour environ kTestPercent % des phrases, fixé par le hash de la phrase normalisée.
bool estTest(const std::string &phraseNormalisee);

// Intervalle [from, to) en positions de point de code.
struct Span {
    std::size_t from;
    std::size_t to;
};

// Phrases d’un texte : fin par . ! ? … suivi d’un espace ou de la fin, ou saut de ligne. Bords coupés.
std::vector<Span> phrases(const std::u32string &texte);

struct Rang {
    std::size_t index;
    std::string id;
    float base;
    float appris;
};

struct Exemple {
    Vec requete;
    std::optional<std::string> choisi;  // nullopt = « none »
};

// Perceptron par paires, local à l’utilisateur. Score de départ = cosinus ; l’apprentissage ajoute des poids par
// fiche (384 + biais) et une classe « none ». Rien n’est appris sans étiquette humaine.
class PersonalRanker {
public:
    // Fiches classées (score appris décroissant, puis id croissant). Ne modifie rien.
    std::vector<Rang> proposer(const Vec &requete, const std::vector<Vec> &vecteurs,
                               const std::vector<std::string> &ids, std::size_t limite) const;
    // Classe prédite en silence (jamais présentée comme un choix). « none » si elle bat la meilleure fiche.
    std::string predit(const Vec &requete, const std::vector<Vec> &vecteurs,
                       const std::vector<std::string> &ids) const;
    // Étiquette humaine. nullopt = « none ». Lève std::invalid_argument si la fiche est inconnue.
    void apprendre(const Vec &requete, const std::vector<Vec> &vecteurs, const std::vector<std::string> &ids,
                   const std::optional<std::string> &choisi);
    // Repart de zéro et rejoue les étiquettes dans l’ordre (déterministe).
    void rejouer(const std::vector<Exemple> &exemples, const std::vector<Vec> &vecteurs,
                 const std::vector<std::string> &ids);
    // État complet, pour comparer deux états exactement.
    Vec instantane() const;

private:
    std::map<std::string, Vec> poidsFiche_;
    std::map<std::string, float> biaisFiche_;
    Vec poidsNone_ = Vec(kDimension, 0.0f);
    float biaisNone_ = 0.0f;
};

// Une ligne du carnet (journal append-only). fiche absent + aucune faux = désactivation.
struct Choix {
    std::string date;
    std::string phrase;
    std::string phraseNormalisee;
    std::string projet;
    std::optional<std::string> fiche;
    bool aucune = false;
    std::string source;  // "choose", "search" ou "none"
    bool test = false;
    std::string cle;
};

Choix nouveauChoix(const std::string &date, const std::string &phrase, const std::string &phraseNormalisee,
                   const std::string &projet, std::optional<std::string> fiche, bool aucune,
                   const std::string &source);

// Dernière ligne par clé (le dernier geste gagne).
std::map<std::string, Choix> derniers(const std::vector<Choix> &lignes);

// Fiche activée pour cette clé, ou nullopt.
std::optional<std::string> fichePour(const std::map<std::string, Choix> &dernier, const std::string &cleValeur);

// Vrai si la clé a un état « aucune » enregistré.
bool aucunePour(const std::map<std::string, Choix> &dernier, const std::string &cleValeur);

struct Etiquette {
    std::string phrase;
    std::optional<std::string> fiche;  // nullopt = none
};

// Étiquettes courantes, dans l’ordre du dernier geste de chaque phrase. Exclut le jeu de test, les désactivations
// et les phrases sans choix.
std::vector<Etiquette> etiquettes(const std::vector<Choix> &lignes);

}  // namespace lectura::processeur
