#pragma once

#include "model.hpp"

namespace lectura {

// Piste préparée -> MP3 (LAME via FFmpeg) : 192 kb/s en stéréo, sans étiquette ID3 ni en-tête Xing,
// comme Mp3.java sur Android. Travaille dans un dossier temporaire voisin de la destination, puis dépose le fichier d’un coup.
// Lève std::runtime_error si la piste est vide ou si FFmpeg échoue.
void exportMp3(const Track &track, const QString &destination);

}  // namespace lectura
