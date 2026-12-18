#pragma once

// Lisibilité du texte (lot 1) : interlettrage, espace entre les mots, hauteur de ligne et marges.
// Trois préréglages (Confort, Standard, Compact) et des valeurs réglables. Module sans widget, testable seul.

#include <QString>
#include <QStringList>

namespace lectura {
struct ReadingLook {
    double letter = 0.3;  // interlettrage, en pixels
    double word = 2.0;    // espace supplémentaire entre les mots, en pixels
    int line = 130;       // hauteur de ligne, en % de la taille de police
    int margin = 100;     // marges autour des blocs, en % de la marge standard
};

/** Noms des préréglages : « Confort », « Standard », « Compact ». */
QStringList readingPresets();
/** Valeurs d’un préréglage ; un nom inconnu donne « Standard ». */
ReadingLook readingPreset(const QString &name);
/** Ramène chaque valeur dans ses bornes : interlettrage 0–2 px, mots 0–8 px, ligne 100–200 %, marges 60–160 %. */
ReadingLook readingClamp(ReadingLook look);
/** Nom du préréglage qui correspond exactement à ces valeurs, ou « Personnalisé ». */
QString readingNameFor(const ReadingLook &look);
}  // namespace lectura
