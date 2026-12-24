# Licences des composants tiers

Lectura : © 2026 ROC W.K.A OUEDRAOGO (initDV). Tous droits réservés. (fichier `LICENSE`). Ce document liste tout ce qui ne vient pas du projet.
Règle du projet : uniquement des licences MIT, Apache-2.0, BSD, ISC, MPL, OFL ou domaine public pour le logiciel.

## 1. Livré avec l'application

| Composant | Rôle | Licence | Source |
|---|---|---|---|
| JetBrains Mono (variable, sous-ensemble latin) | Police de toute l'interface | SIL Open Font License 1.1 (`fonts/OFL-JetBrainsMono.txt`) | https://github.com/JetBrains/JetBrainsMono, paquet `@fontsource-variable/jetbrains-mono` 5.3.0 |

Le code, les robots SVG, les icônes, les dictionnaires de mots-clés, les textes d’exemple et le
convertisseur texte → phonèmes écrits pour Lectura restent protégés par le droit d’auteur de Lectura (tous droits réservés, fichier `LICENSE`). Les données Atlas ci-dessous
conservent leurs licences propres.
Aucune bibliothèque JavaScript tierce n'est chargée au démarrage.

### Données géographiques et célestes de l’Atlas

- **Natural Earth**, données géographiques 1:50m et 1:10m, domaine public :
  [instantané des couches vectorielles](https://github.com/nvkelso/natural-earth-vector/tree/ca96624a56bd078437bca8184e78163e5039ad19).
  Lectura projette et simplifie les contours ; les cartes n’ont pas valeur de référence légale.
- **d3-celestial**, Olaf Frohn, BSD-3-Clause :
  [instantané du catalogue céleste](https://github.com/ofrohn/d3-celestial/tree/7e720a3de062059d4c5400a379146a601d9010e0).
  Étoiles XHIP (Anderson & Francis), limites IAU (Davenhall & Leggett), objets Messier
  (Hartmut Frommert / SEDS). Cartes Lectura calculées à partir de ces données, coordonnées J2000.

Copyright (c) 2015, Olaf Frohn
All rights reserved.

Redistribution and use in source and binary forms, with or without modification, are permitted provided that the following conditions are met:

1. Redistributions of source code must retain the above copyright notice, this list of conditions and the following disclaimer.

2. Redistributions in binary form must reproduce the above copyright notice, this list of conditions and the following disclaimer in the documentation and/or other materials provided with the distribution.

3. Neither the name of the copyright holder nor the names of its contributors may be used to endorse or promote products derived from this software without specific prior written permission.

THIS SOFTWARE IS PROVIDED BY THE COPYRIGHT HOLDERS AND CONTRIBUTORS "AS IS" AND ANY EXPRESS OR IMPLIED WARRANTIES, INCLUDING, BUT NOT LIMITED TO, THE IMPLIED WARRANTIES OF MERCHANTABILITY AND FITNESS FOR A PARTICULAR PURPOSE ARE DISCLAIMED. IN NO EVENT SHALL THE COPYRIGHT HOLDER OR CONTRIBUTORS BE LIABLE FOR ANY DIRECT, INDIRECT, INCIDENTAL, SPECIAL, EXEMPLARY, OR CONSEQUENTIAL DAMAGES (INCLUDING, BUT NOT LIMITED TO, PROCUREMENT OF SUBSTITUTE GOODS OR SERVICES; LOSS OF USE, DATA, OR PROFITS; OR BUSINESS INTERRUPTION) HOWEVER CAUSED AND ON ANY THEORY OF LIABILITY, WHETHER IN CONTRACT, STRICT LIABILITY, OR TORT (INCLUDING NEGLIGENCE OR OTHERWISE) ARISING IN ANY WAY OUT OF THE USE OF THIS SOFTWARE, EVEN IF ADVISED OF THE POSSIBILITY OF SUCH DAMAGE.

### Mesures animalières et exoplanètes

- **AnimalTraits** : M. E. Herberstein et al., *AnimalTraits – a curated animal trait database for body mass, metabolic rate and brain size*, Scientific Data 9, 265 (2022), [DOI 10.1038/s41597-022-01364-9](https://doi.org/10.1038/s41597-022-01364-9). La base est dédiée au domaine public sous [CC0 1.0](https://creativecommons.org/publicdomain/zero/1.0/). [Instantané `observations.csv`](https://github.com/animaltraits/animaltraits.github.io/blob/06c872793e83d448538a12f6f98dbad389a86703/docs/observations.csv). Les SVG Lectura montrent des synthèses des relevés et citent les observations dans les descriptions ; ce ne sont pas des portraits des espèces.
- **NASA Exoplanet Archive**, [données publiées et réutilisables avec attribution](https://exoplanetarchive.ipac.caltech.edu/docs/faq.html), valeurs de la table historique des planètes confirmées, [instantané InterImm](https://github.com/InterImm/nasa-exoplanet-archive/blob/006156f5fe9af6f9c2978115afe38d2d2b150789/dataset/confirmed_exoplanets.csv). Lectura reprend des mesures et en trace de nouveaux graphiques ; ce n’est pas un inventaire de découvertes à jour. [Citation demandée](https://exoplanetarchive.ipac.caltech.edu/docs/acknowledge.html) :

  > This research has made use of the NASA Exoplanet Archive, which is operated by the California Institute of Technology, under contract with the National Aeronautics and Space Administration under the Exoplanet Exploration Program.

### Éléments chimiques de l’Atlas — CC BY-SA 3.0

Les 118 fiches de `src/modules/atlas/collections/elements.json` et leurs SVG dans l’APK
sont une adaptation Lectura de **[Periodic-Table-JSON](https://github.com/Bowserinator/Periodic-Table-JSON/tree/a4859536499c2cb7ddf2666d8273e4ec98084d0a)**,
par Bowserinator et les [contributeurs du jeu de données](https://github.com/Bowserinator/Periodic-Table-JSON/graphs/contributors),
notamment d’après les articles Wikipédia crédités par `source` dans l’instantané amont.
[Notice d’origine](https://github.com/Bowserinator/Periodic-Table-JSON/blob/a4859536499c2cb7ddf2666d8273e4ec98084d0a/LICENSE.md) ·
[Licence Creative Commons Attribution – Partage dans les mêmes conditions 3.0 non transposé (texte juridique)](https://creativecommons.org/licenses/by-sa/3.0/legalcode).

Lectura traduit les noms, limite l’inventaire aux numéros atomiques 1–118 et dessine les
répartitions par couche de l’atome neutre. Aucun résumé, visuel ou modèle 3D amont n’est
redistribué. Ces **fiches et illustrations** restent sous **CC BY-SA 3.0** : conserver le crédit,
le lien de licence et signaler les adaptations ; redistribuer les adaptations sous la même licence
ou une licence compatible. Cette licence ne remplace pas le droit d’auteur de Lectura (fichier `LICENSE`).
Les dessins mathématiques et le pilote Animalier et Tech sont des créations Lectura, tous droits réservés.
Le pilote ne redistribue ni photos, ni illustrations, ni jeux de données externes.

### Références de l’Atlas Atelier

- **MDN Web Docs**, auteurs et contributeurs indiqués dans l’historique de chaque page : courts extraits anglais et français, reproduits avec leur crédit, sous [CC BY-SA 2.5](https://creativecommons.org/licenses/by-sa/2.5/). Les extraits sont raccourcis et le balisage est retiré. https://github.com/mdn/content/blob/e21e38d7e664b58b5ff6f050dc4f43e247d98d11/LICENSE.md
- **tldr-pages**, auteurs et contributeurs du projet, sous [CC BY 4.0](https://creativecommons.org/licenses/by/4.0/) pour les courts extraits d’aide-mémoire : adaptation des emplacements à substituer et de la mise en forme. https://github.com/tldr-pages/tldr/blob/be87019246c3e2839b725be4a7b30359ff2463a1/LICENSE.md
- **W3C/WHATWG et auteurs des spécifications**, fragments de contrats et types liés à leur spécification via [Webref](https://github.com/w3c/webref) 3.88.0 ; **MDN**, métadonnées `mdn-data` et `@mdn/browser-compat-data` sous [CC0](https://creativecommons.org/publicdomain/zero/1.0/).
- **NIST**, SP 800-53 révision 5, catalogue OSCAL 5.2.0 sous [CC0](https://creativecommons.org/publicdomain/zero/1.0/), extraits de critères défensifs non assimilables à un audit. **Linux man-pages**, signatures C et brefs intitulés, auteurs et notices par page. **PostgreSQL**, signatures et courts exemples de la documentation 17, [PostgreSQL License](https://www.postgresql.org/about/licence/).

Le répertoire affiche les crédits et la référence épinglée ; la galerie et son inventaire reprennent les liens d’origine. Les extraits conservent leur licence. Les figures et exercices originaux ne redistribuent aucun visuel ni média d’amont.

## 2. Chargé seulement si l'utilisateur télécharge la voix « Lectura HD »

Ces fichiers ne sont pas dans le dépôt Git. `tools/fetch_voice.mjs` les place dans `models/` au moment du déploiement.

| Composant | Rôle | Licence | Source |
|---|---|---|---|
| onnxruntime-web 1.20.1 (`ort.wasm.min.mjs`, `ort-wasm-simd-threaded.mjs`, `.wasm`) | Exécute le modèle de voix dans le navigateur | MIT | https://github.com/microsoft/onnxruntime |
| Voix Piper `fr_FR-siwis-medium` (fichier `.onnx` + `.onnx.json`) | Modèle de la voix française | Voir ci-dessous | https://huggingface.co/rhasspy/piper-voices (révision `6b9cfaac…`) |
| Kokoro v1.0 INT8 (archive Sherpa-ONNX, PC et Android) ; Pocket TTS / Estelle (PC à venir) | Voix supplémentaires | Voir la section « Voix Lectura HD » | https://github.com/k2-fsa/sherpa-onnx ; https://huggingface.co/hexgrad/Kokoro-82M ; https://github.com/ByBrawe/Okuvia-models |

### Voix Lectura HD : licences et clauses d’usage (Android et PC)

Les voix se téléchargent à la demande dans Lectura (Android et PC) ; elles ne sont pas livrées dans l’application. Les mentions ci-dessous sont affichées dans À propos et doivent être conservées. Une voix ne se publie pas avant que sa ligne soit validée. Les licences de **données** (voix) ne sont pas des licences logicielles ; leurs clauses s’appliquent en plus de la licence MIT de Lectura.

| Voix (identifiant) | Modèle et jeu de données | Licence | Clause à respecter |
|---|---|---|---|
| **Estelle** (`estelle`, PC à venir) | Kyutai Pocket TTS, poids officiels ; conversion ONNX par Okuvia ; source de l’export : Apache-2.0 | **CC BY 4.0** | Citer Kyutai (Pocket TTS) et Okuvia (conversion ONNX). Le fichier `VOICE_ATTRIBUTION.md` du ZIP reste inclus. Pas de clonage de voix. Mention : « Kyutai Pocket TTS et voix Estelle · CC BY 4.0 · ONNX par Okuvia ». |
| **Kokoro · Siwis** (`kokoro-siwis`) | Kokoro v1.0 INT8 (hexgrad/Kokoro-82M), archive Sherpa-ONNX (k2-fsa) ; voix `ff_siwis` issue du corpus SIWIS | **Apache-2.0** (poids, moteur et archive) ; voix `ff_siwis` : corpus SIWIS **CC BY 4.0** | Conserver les avis Apache-2.0 (Kokoro, Sherpa-ONNX). Citer le corpus SIWIS (Université d’Édimbourg). L’archive contient des données **eSpeak NG (GPLv3)** : Lectura ne les installe pas et Kokoro ne les utilise pas (phonétisation de Lectura, MIT). Mention : « Kokoro-82M / Sherpa-ONNX · Apache-2.0 · voix ff_siwis : SIWIS French Speech Synthesis Database, University of Edinburgh · CC BY 4.0 ». |
| **multilingual-e5-small** (Cerveau, `6a0d452a…`) | Modèle d’embedding int8 (`model_qint8_avx512_vnni.onnx`) et tokenizer (`tokenizer.json`), embarqués dans la pré-version Android (Cerveau, éteint par défaut), SHA-256 vérifiés | **MIT** | Copyright (c) Microsoft Corporation — licence MIT. Mention : « multilingual-e5-small — Copyright (c) Microsoft Corporation — licence MIT (révision 6a0d452a…) ». Licence du tokenizer XLM-R d’origine : non trouvée sur sa fiche, laissée vide. | https://huggingface.co/intfloat/multilingual-e5-small |
| **Piper** (moteur) | rhasspy/piper, exécuté par ONNX Runtime | **MIT** | Conserver l’avis MIT. Les voix Piper gardent chacune leur propre licence (lignes ci-dessous). |
| **Siwis** (`siwis`) | Piper `fr_FR-siwis-medium`, corpus SIWIS | **CC BY 4.0** | Citer le corpus SIWIS, Université d’Édimbourg. Mention : « SIWIS French Speech Synthesis Database · University of Edinburgh · CC BY 4.0 ». |
| **MLS 1 à 6** (`mls_f1` à `mls_f3`, `mls_m1` à `mls_m3`) | Piper `fr_FR-mls-medium`, 125 locuteurs ; corpus Multilingual LibriSpeech (OpenSLR 94) | **CC BY 4.0** | Citer le corpus MLS (OpenSLR 94). Les six voix partagent un seul modèle. |
| **UPMC** (`upmc`) | Piper `fr_FR-upmc-medium` ; corpus UPMC (Jessica, Pierre) | **CC BY-SA 4.0** | Citer les auteurs du corpus. **Partage à l’identique** : une adaptation redistribuée doit rester en CC BY-SA 4.0. |

**Tom** (`tom`) : **retirée de l’application** (version 1.0.0, décision de Rak). Aucune voix Tom n’est proposée ni téléchargée ; sa licence AGPLv3 ne s’applique donc plus à Lectura.

**Vérifications de licence pour la version 1.0.0** (faites le 2026-12-24 sur les sources publiques ; à relire avant commercialisation) :

- **Kokoro-82M** (moteur et poids, `kokoro-siwis`) : Apache-2.0, déclaré dans les métadonnées du modèle hexgrad/Kokoro-82M. Le modèle a été entraîné en partie sur SIWIS (CC BY 4.0) : la mention SIWIS ci-dessous est donc requise. Aucun doute sur la licence du modèle.
- **Voix `ff_siwis`** (Kokoro) : licence Apache-2.0 du pack de voix ; le corpus SIWIS reste CC BY 4.0 (crédit obligatoire). Doute mineur : les notices de voix Kokoro ne sont pas toujours cohérentes entre dépôts ; la mention SIWIS est conservée par prudence.
- **Estelle** (Kyutai Pocket TTS, poids et voix) : les poids Pocket TTS sont annoncés CC BY 4.0 par Kyutai, avec un avis d’usage (pas de clonage ni d’usurpation sans consentement). La voix Estelle est un enregistrement de Kyutai déclaré CC0 pour l’usage libre. **Doute** : la fiche officielle est protégée par un formulaire d’accès (« gated ») et une source secondaire annonce MIT pour le code ; la mention Kyutai est à conserver, et la page de la fiche officielle doit être relue avant publication. Le texte « source de l’export : Apache-2.0 » ci-dessus concerne l’export ONNX d’un tiers : à vérifier.
- **UPMC** (`upmc`) : la fiche `MODEL_CARD` de rhasspy/piper-voices indique **CC BY-SA 4.0** (corpus MaryTTS). **Doute** : un packageur tiers annonce « MIT » pour le même modèle. La fiche officielle prime : CC BY-SA 4.0 est retenu.
- **Fiches Atlas** (les 100 fiches du Processeur, paquet `atlas-index-650-v1`, dépôt `initDV/atlas`) : **aucune licence déclarée** (pas de fichier LICENSE, pas de mention dans le README, licence GitHub vide). **Point bloquant** pour la distribution : une licence explicite de l’auteur est nécessaire avant de publier l’APK 1.0.0 au public, ou les fiches doivent être retirées de l’APK.

Décision de Rak (1.0.0) : les autres voix restent, avec ces mentions.

**Gilles** (`gilles`) : **retiré du PC** et de l’index (demande 9, D43). La fiche annonce CC0, mais la voix de base Ryan est CC BY-NC-SA 4.0 (usage non commercial, partage à l’identique). Elle ne sera pas diffusée tant que la licence n’est pas vérifiée.

Vérifications faites sur les fiches `MODEL_CARD` de `rhasspy/piper-voices` (révision lue le 2026-12-24) et sur le dépôt `ByBrawe/Okuvia-models`. Les fichiers eux-mêmes (`.onnx`, `.onnx.json`) ne sont pas recontrôlés ici.

### Composants volontairement non utilisés

| Composant | Raison |
|---|---|
| espeak-ng (phonétisation habituelle de Piper, version web seulement) | GPLv3. Dans la version web, remplacé par un convertisseur français écrit pour Lectura (`src/modules/voice/g2p_fr.js`, MIT). |
| meSpeak.js | Dérivé d'espeak (GPL). |
| ffmpeg.wasm | Cœur compilé sous GPL/LGPL et ≈ 30 Mo. Le MP4 est produit par le navigateur quand il le sait, sinon WebM. |
| Lucide (icônes) | Licence ISC acceptable, mais les icônes ont été redessinées pour n'avoir aucune dépendance. |

## 3. Outils de développement (jamais envoyés à l'utilisateur)

| Outil | Licence |
|---|---|
| Vite | MIT |
| Vitest | MIT |
| ESLint | MIT |
| Prettier | MIT |
| onnxruntime-web (source des fichiers copiés dans `models/ort/`) | MIT |

Seules les dépendances directes déclarées dans `package.json` sont listées ; leurs propres dépendances restent sur la
machine de développement et ne sont jamais publiées.

## lamejs (encodeur MP3)

- Fichier : `src/vendor/lamejs/lame.min.js` (copie locale, chargée à la demande pour l'export audio).
- Licence : **LGPL-3.0** — texte intégral dans `src/vendor/lamejs/LICENSE`.
- Source : https://github.com/zhuker/lamejs (portage JavaScript de LAME : https://lame.sourceforge.io/).
- Conformité LGPL : lamejs est chargé comme fichier séparé (pas de modification du cœur), la licence est
  conservée à côté du bundle, et cette mention atteste l'usage de LAME dans Lectura.

## fix-webm-duration 1.0.6 : MIT
Copyright (c) 2018 Yury Sitnikov. Écrit la durée dans les WebM enregistrés. Copiée dans src/vendor/fixwebm/ (licence jointe).
