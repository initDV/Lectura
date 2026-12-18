#pragma once

// Logique pure de la bibliothèque de projets (sans Qt, testable seule).
// Reprend les règles de la version Web (src/ui/projets.js) et d’Android (Screens.java, Project.java).

#include <cstddef>
#include <string>
#include <vector>

namespace lectura::library {

// NFD sans marques, minuscules : « Élève » -> « eleve ». Couvre le français et le latin courant.
std::string foldForSearch(const std::string &utf8);

// Recherche : vrai si la requête (repliée) est contenue dans le titre (replié). Requête vide : vrai.
bool titleMatches(const std::string &title, const std::string &query);

enum class Order { Recent, Oldest, Title };

struct Entry {
    std::string title;     // titre enregistré (peut être vide)
    std::string modified;  // date ISO 8601 UTC, comparée comme texte
};

// Indices des projets à afficher, filtrés puis triés. Le titre vide est remplacé par `untitled` pour le tri.
std::vector<std::size_t> arrange(const std::vector<Entry> &entries, const std::string &query, Order order,
                                 const std::string &untitled);

// « {titre} (copie) » ; le titre source est tronqué à 180 caractères, comme la version Web.
std::string copyTitle(const std::string &pattern, const std::string &title);

// Titre saisi : espaces retirés aux extrémités, 200 caractères au plus.
std::string cleanTitle(const std::string &title);

// Nom de fichier sans extension issu du titre : caractères interdits remplacés, pas de point initial,
// 120 octets au plus (coupé sur une limite UTF-8). Vide -> `fallback`.
std::string fileStem(const std::string &title, const std::string &fallback);

// Évite d’écraser un fichier existant : « nom.ext » devient « nom (2).ext », « nom (3).ext », etc.
std::string uniqueName(const std::string &name, const std::vector<std::string> &taken);

/** Type d’un export d’après son extension : MP4 et WebM (vidéo), MP3 (audio), le reste à part. */
enum class MediaKind { Video, Audio, Other };
MediaKind mediaKind(const std::string &fileName);
/** Nouveau nom d’un export : titre nettoyé (fileStem) et extension d’origine, « (2) » si le nom est pris.
 *  `taken` ne doit pas contenir le fichier renommé lui-même. */
std::string renamedFile(const std::string &fileName, const std::string &title, const std::vector<std::string> &taken);

// Dossier des projets : `configured` s’il est renseigné, sinon <home>/Lectura/Projets.
std::string projectsFolder(const std::string &configured, const std::string &home);

}  // namespace lectura::library
