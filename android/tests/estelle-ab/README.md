# Comparer Estelle sur une même VM Android, sans modifier Lectura

Ce dossier est une **instrumentation CI**, pas un moteur intégré à Lectura. Aucun essai à installer sur un téléphone. Les sources de production et celles du banc existant doivent passer `git diff --exit-code 2f84762 -- android/src android/voice-bench/src android/voice-bench/assets`.

## Entrées vérifiées

- Banc Android historique `46504970968`, signé de nouveau pour l'agent avec un certificat éphémère. Les entrées non-signature de l'APK sont comparées après signature. Le ZIP INT8 de ce run remplace **uniquement** `flow_lm_main.onnx`, pas la voix, le tokenizer ni Mimi. Le pack Estelle standard est installé avant de couper le réseau.
- Pocket TTS **v4.0.1** (binaire amont 3.3.0 / commit `a922b912dfa366975294afb568d815b305acde5d`), xn/ptts du lock amont, CPU **f32**, français, état Estelle, pas de clonage. Les trois fichiers officiels ont les mêmes révisions et SHA-256 que l'essai Linux `46513663022`. Le pont charge le modèle à partir des fichiers locaux, pas d'un serveur HTTP. Chargement/décodage/audio de référence Rust, avec adaptation du chargement, du tokenizer JSON et de la graine phrase par phrase pour le banc. Le modèle exporté, le RNG et le chemin de synthèse ONNX ne sont pas bit à bit ceux de Rust : le résultat mesure une **variante moteur + représentation du modèle**, pas la seule bibliothèque de calcul.
- `android-estelle-rust.yml` construit la bibliothèque et le JNI avec le NDK et l'ABI cible, vérifie le verrou Cargo, publie SHA et licence. Build `46522295557` pour x86_64-v3 et arm64-v8a générique ; **la seconde ABI n'est pas exécutée**. Le runner ARM64 ne propose pas KVM. La compatibilité, la consommation et le gain sur un Android ARM64 physique restent à établir.

## Mesure

Un seul Android 12 / API 31 x86_64, KVM, 4 vCPU / 6 Gio, même identifiant de boot. Le modèle de CPU par défaut de l'émulateur masquait AVX2 ; le banc utilise `-qemu -cpu host` pour **tous** les profils et refuse le départ si les instructions x86-64-v3 requises manquent. Packs installés avant le mode avion, absence de réseau actif vérifiée avant/après chaque prise. Un court test Rust vérifie le chargement réel et la synthèse avant les 100 phrases. Tour 1 `REFERENCE → PREPACK → INT8 → RUST` ; tour 2 dans l'ordre inverse pour limiter un biais linéaire d'ordre. Aucun changement de VM, aucun rendu de profils en concurrence.

| Profil | Backend | Prépacking | Fils configurés |
|---|---|---|---:|
| `REFERENCE` | ORT CPU, graphes habituels | non | 4 (conditionneur texte 1) |
| `PREPACK` | idem | oui | 4 (conditionneur texte 1) |
| `INT8` | ORT, FlowLM principal quantifié dynamiquement | oui | 2 (conditionneur texte 1) |
| `RUST` | Pocket TTS, xn CPU f32 | sans objet | 4 pour xn ; pipeline de décodage amont |

`PREPACK` isole le réglage. `INT8` est le profil historique et cumule trois réglages ; ce n'est pas une mesure « INT8 seul ». Une prise froide utilise un **nouveau processus**, pas un cache disque OS vidé ; la chaude conserve le même PID et les mêmes poids ouverts, mais refait 100 appels sans fichier audio en cache. Installations, téléchargements et amorce de la VM hors chrono.

- Le même `SpeechPlan` et le même `VoiceRender` créent le WAV mono PCM16 24 kHz, avec les mêmes traitements et règles de pause Estelle. La source et le plan normalisé sont empreintés.
- `wav_pret_ms` s'arrête au WAV entier et aux repères en mémoire. **`wav_reperes_prets_ms`** s'arrête après fermeture des fichiers WAV/SRT/repères sur le stockage du banc. `premier_son_ms` utilise la tête AudioTrack sur le début du fichier, pas une mesure au micro ni une lecture intégrale ; la lecture ne démarre qu'après le second chronomètre.
- `chargement_ms` vaut zéro à chaud ; `generation_ms` inclut le plan et l'assemblage. RSS absolu de l'application moteur incluse, `/proc/self/status` toutes les 500 ms jusqu'au livrable, donc un **pic échantillonné**, pas un maximum matériel ni la mémoire de la VM.
- Après le chrono : SHA du WAV, 100 fenêtres de visèmes vérifiées par prise (pas d'alignement par phonème), témoin AVC/AAC court relu sur chaque prise chaude (pas un export de production). Pas de validation d'interruption en plein appel JNI dans cet essai.

## Contrôle et preuves

`android-estelle-ab.yml` publie le témoin court, puis `Estelle-AB-tour-{1,2}` avec les mesures, le WAV entier, le SRT, les repères UTF-16 et le témoin MP4. `android-estelle-ab-audit.yml` relit ces fichiers (pas une nouvelle mesure). L'audit hors réseau vérifie le plan connu de 100 phrases, les durées, les silences, les empreintes, les niveaux, les horloges et la correspondance entre texte, repères et SRT. Il détecte aussi l'identité exacte ou non des sorties. Whisper small et Allosaurus donnent des indices de diction sur les sons émis ; ils ne remplacent ni l'écoute ni la confirmation d'une liaison.

Le score principal est le délai jusqu'au **WAV complet et ses repères**, avec RAM, durée audio et écarts de transcription en regard. Deux paires par profil sont descriptives, pas un intervalle de confiance. Aucune extrapolation vers le Redmi ni changement par défaut sans décision séparée.
