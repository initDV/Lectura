#pragma once

// Brouillon automatique, comme Android (draft.json) : l’état du projet ouvert est gardé à part et repris au lancement.
// Rien n’est écrit dans le dossier des projets (D29).

#include <QJsonObject>
#include <QString>
#include <optional>

namespace lectura::draft {

struct State {
    QJsonObject project;  // projet tel que la fenêtre le tient
    QString projectPath;  // fichier .lectura enregistré, vide si le projet n’a jamais été enregistré
    QString audioPath;    // audio importé, pas encore copié à côté du projet (D18)
    bool dirty = false;   // modifications non enregistrées
};

// Fichier du brouillon dans les données de l’application ; LECTURA_TEST_DRAFT le remplace (tests).
QString defaultPath();

// Écrit l’état si son contenu a changé depuis `lastKey` (vrai dans ce cas). Texte vide : le brouillon est supprimé, comme Android.
bool store(const QString &file, const State &state, QString &lastKey);

// Lit le brouillon s’il existe, est lisible et contient du texte.
std::optional<State> load(const QString &file);

// Supprime le brouillon (modifications abandonnées à la fermeture).
void discard(const QString &file);

// Après un enregistrement réussi : le brouillon disparaît et ne revient pas au lancement suivant (comme Android, save()).
void saved(const QString &file, const State &state, QString &lastKey);

}  // namespace lectura::draft
