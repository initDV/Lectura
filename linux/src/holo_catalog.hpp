#pragma once

// Hologrammes installés (PC) : déclencheurs lus dans les packs de l’Atlas, comme HoloCatalog.load sur Android,
// et détecteur émotionnel chargé depuis data/sentiments_fr.json (copié dans les ressources par CMake).

#include "holo_plan.hpp"

#include <QByteArray>
#include <QString>

#include <vector>

namespace lectura {

/** Hologrammes des domaines installés sous `root` (un ZIP par domaine). Un identifiant n’est retenu qu’une fois. */
std::vector<holo::TriggerEntry> installedHolograms(const QString &root);

/** SVG d’un hologramme installé (même domaine que installedHolograms, même ordre). Vide si absent ou illisible. */
QByteArray installedHologramSvg(const QString &root, const QString &id);

/** Détecteur émotionnel à partir du lexique des ressources. `loaded` indique si le fichier a été lu. */
holo::Gate emotionGate(const QString &assets, bool *loaded);

}  // namespace lectura
