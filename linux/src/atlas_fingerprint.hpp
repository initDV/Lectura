#pragma once

// Empreinte de contenu de l’Atlas installé, calculée comme le Cerveau (src/cerveau/candidats/atlas.py,
// _atlas_content_sha256) : SHA-256 de chaque fichier .json, dans l’ordre des noms, sous la forme
//   nom UTF-8, NUL, contenu, NUL.
// Les manifestes sont inclus. Les autres fichiers sont ignorés.
//
// Lectura range chaque pack installé sous son identifiant de domaine : « <domaine>/<nom du fichier> ».
// Ainsi l’empreinte d’un Atlas installé égale celle du même arbre lu par le Cerveau (dossier domaine/fichiers).
// Les noms sont triés comme des chaînes (ordre du mode ZIP du Cerveau).
// Une seule archive par domaine est acceptée : deux archives donnent une empreinte vide (aucun BACKLOG).

#include <QByteArray>
#include <QString>

#include <utility>
#include <vector>

namespace lectura::atlasid {

struct JsonFile {
    QString name;        // « slug/fichier.json » (ou « packs-index.json »)
    QByteArray content;
};

/** Empreinte (hexadécimale minuscule) d’une liste de fichiers JSON. Liste vide : chaîne vide. */
QString contentSha256(std::vector<JsonFile> files);

/** Les fichiers .json d’un pack ZIP, nommés « domaine/nom ». Pack illisible : liste vide. */
std::vector<JsonFile> packJsonFiles(const QString &domain, const QString &zipPath);

/**
 * Empreinte de l’Atlas installé dans root (un dossier par domaine, une archive .zip par domaine).
 * Aucun pack, pack illisible, ou plusieurs archives dans un même domaine : chaîne vide.
 */
QString installedSha256(const QString &root);

}  // namespace lectura::atlasid
