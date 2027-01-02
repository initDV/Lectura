# Suite complète, une fois — run 52482823988, commit a27863e

Source : annotations du job `android` (lisibles par l’API). Les journaux du job et l’artefact `Lectura-atlas-repetitions` ne se téléchargent pas depuis le sandbox (EOF). Aucun essai répété n’a été demandé (`repetitions_atlas` vide) : aucun chiffre d’essai.

## Résultat
- Job `android` : échec (Test Android 12).
- Un seul test en échec : `atlas-natif` (instrumentation `atlas-en-avion`), au contrôle d’horloge ajouté dans AtlasChecks.
- Échec émulateur « Phase recuperation-du-rapport · code 1 » (même phase que sur 52386463118 et 52433014883).
- Le test s’arrête avant la vérification MP4 des hologrammes : le rendu MP4 n’est pas évalué par cette suite.

## Recul de l’horloge (MediaPlayer, sans seek)
- Message : « L’horloge de lecture a reculé 1 fois (pire : 70.0 ms) sans seek ; journal d’export : 166 images ; reculs d’horloge : 1 ».
- Journal : images 165 et 166 à horloge 12000 ms (Δ +0), lecture false, entrée cpu-001-system-overview=1 (une entrée).
- Attribution : le recul vient de la valeur lue par `Reading.time()` (MediaPlayer.getCurrentPosition) dans le test, pendant la lecture, sans seek. Non attribué à la sortie d’export elle-même.

## APK « non validé »
- Artefact `Lectura-APK-non-valide` : id 18128801927, 120 380 007 octets, non expiré (vérifié par API, non téléchargé).
- Empreinte SHA-256 (annotation CI) : 085ff0bcfd9083817eb760c8b47b8eac58c6bb7c5d9e9dbac51ae90f7f001ee5
- Lien du run : https://github.com/initDV/Lectura/actions/runs/52482823988

## Annotations brutes (filtrées)
```
Échec émulateur API 31 | Phase recuperation-du-rapport · code 1 
Instrumentation Android · atlas-en-avion | Code de retour 0 ; · attendu - · affiché - · exporté -     image 165 · réel 12789 ms (Δ 63) · horloge 12000 ms (Δ +0) · lecture false · attendu - · affiché - · exporté -     image 166 · réel 12932 ms (Δ 143) · horloge 12000 ms (Δ +0) · lecture false · attendu - · affiché - · exporté - 	at io.github.initdv.***.DeviceChecks.require(DeviceChecks.java:361) 	at io.github.initdv.***.AtlasChecks.record(AtlasChecks.java:391) 	at io.github.initdv.***.AtlasChecks.stage(AtlasChecks.java:349) 	at io.github.initdv.***.AtlasChecks.run(AtlasChecks.java:46) 	at io.github.initdv.***.DeviceChecks.lambda$onStart$15$io-github-initdv-***-DeviceChecks(DeviceChecks.java:109) 	at io.github.initdv.***.DeviceChecks$89.run(D8$$SyntheticClass:0) 	at io.github.initdv.***.DeviceChecks.check(DeviceChecks.java:194) 	at io.github.initdv.***.DeviceChecks.onStart(DeviceChecks.java:109) 	at android.app.Instrumentation$InstrumentationThread.run(Instrumentation.java:2248)   INSTRUMENTATION_STATUS_CODE: 0 INSTRUMENTATION_RESULT: stream= LECTURA_COMPLETE  INSTRUMENTATION_CODE: 0 
API 31 · atlas-en-avion | LECTURA_ERROR atlas-natif : java.lang.AssertionError: L’horloge de lecture a reculé 1 fois (pire : 70.0 ms) sans seek ; journal d’export : 166 images ; reculs d’horloge : 1 ; entrées par hologramme : {cpu-001-system-overview=1}
API 31 · svg-rendu | LECTURA_OK svg-rendu planches/android-holo-anime-exposure-sheet.svg=aeb35ba69a230ce3
LECTURA_OK svg-rendu planches/android-holo-asyncio-backpressure.svg=ec7c3ae7a0eb0349
LECTURA_OK svg-rendu planches/android-holo-bash-coproc.svg=287227952b710c89
LECTURA_OK svg-rendu planches/android-holo-browser-render-pipeline.svg=64b055755969a9b5
LECTURA_OK svg-rendu planches/android-holo-calc-dependency-graph.svg=80a6a5595644d341
LECTURA_OK svg-rendu planches/android-holo-chatgpt-tool-cycle.svg=3f7a30aeed296c85
LECTURA_OK svg-rendu planches/android-holo-claude-project-artifact.svg=fc40ac9e0c68976d
LECTURA_OK svg-rendu planches/android-holo-cpu-five-stage-hazard.svg=47ca058506753bc7
LECTURA_OK svg-rendu planches/android-holo-cpuset-affinity.svg=4f68b261879c594f
LECTURA_OK svg-rendu planches/android-holo-csp-response-nonce.svg=9961725629e3ab20
LECTURA_OK svg-rendu planches/android-holo-ddr5-subchannels.svg=d0535bfde692f2ec
LECTURA_OK svg-rendu planches/android-holo-dhcpv4-dora.svg=394dad1d5996ef97
LECTURA_OK svg-rendu planches/android-holo-dns-recursive-delegation.svg=e8ed86b7aa132449
LECTURA_OK svg-rendu planches/android-holo-epoll-drain-eagain.svg=5109680bfd4915ff
LECTURA_OK svg-rendu planches/android-holo-ext4-ordered-journal.svg=1f4d3e12bea8fa4f
LECTURA_OK svg-rendu planches/android-holo-fd-cloexec-exec.svg=e2d53ca4113d26d6
LECTURA_OK svg-rendu planches/android-holo-flatpak-file-portal.svg=1789336d7e6df0e6
LECTURA_OK svg-rendu planches/android-holo-gemini-multimodal-timeline.svg=b050302cfe55b79c
LECTURA_OK svg-rendu planches/android-holo-hdd-seek-rotation.svg=438868ed5abe2984
LECTURA_OK svg-rendu planches/android-holo-http-cache-vary-304.svg=23584939f1f626b0
LECTURA_OK svg-rendu planches/android-holo-http3-quic-streams.svg=6e4630d0b96dc14a
LECTURA_OK svg-rendu planches/android-holo-incident-response-loop.svg=93ae512a1fa393e7
LECTURA_OK svg-rendu planches/android-holo-linux-user-namespace-map.svg=1f9614e30d683bf3
LECTURA_OK svg-rendu planches/android-holo-make-incremental.svg=3eb1b1430c8e4795
LECTURA_OK svg-rendu planches/android-holo-mount-propagation.svg=9ae0dbda27cfb690
LECTURA_OK svg-rendu planches/android-holo-nvme-queues-ftl.svg=f1ef72db17ea9361
LECTURA_OK svg-rendu planches/android-holo-pcie-width-training.svg=0d5ac6fbfde3ce25
LECTURA_OK svg-rendu planches/android-holo-pentest-scope-evidence.svg=33beeca8236bf2d4
LECTURA_OK svg-rendu planches/android-holo-pkce-code-verifier.svg=0ac4106bde75846d
LECTURA_OK svg-rendu planches/android-holo-python-generator-send.svg=c1e9440920cfb7b4
LECTURA_OK svg-rendu planches/android-holo-rj45-t568b.svg=7b9bca53b5cd975a
LECTURA_OK svg-rendu planches/android-holo-source-map-origin.svg=bf305205dfede940
LECTURA_OK svg-rendu planches/android-holo-systemd-socket-activation.svg=5f8f8293cf4067b4
LECTURA_OK svg-rendu planches/android-holo-tiktok-vertical-edit.svg=1798f9ed4f3ad747
LECTURA_OK svg-rendu planches/android-holo-vlan-8021q-trunk.svg=93bdcbf00faf9adb
LECTURA_OK svg-rendu planches/android-holo-wayland-clipboard-mime.svg=7b1ca322c727d4a2
LECTURA_OK svg-rendu planches/android-holo-wayland-frame-cycle.svg=75e802c544866464
LECTURA_OK svg-rendu planches/android-holo-webauthn-origin-challenge.svg=2ed541cafd4ea75f
LECTURA_OK svg-rendu planches/android-holo-wifi-hidden-node-rts-cts.svg=7214a6e6c0c03e3f
LECTURA_OK svg-rendu planches/android-holo-xargs-nul-safe.svg=0c09b5f106b196a5
LECTURA_OK svg-rendu characters/aicha.svg=15676ad6f28ab163
LECTURA_OK svg-rendu characters/charlotte.svg=443286c5110a242f
LECTURA_OK svg-rendu characters/doriane.svg=96d8d225123e2aac
LECTURA_OK svg-rendu characters/monique.svg=669902770158e051
LECTURA_OK svg-rendu characters/prisca.svg=48ac129b3be70b00
LECTURA_OK svg-rendu characters/robot_***.svg=8b179d3301eaaa90
LECTURA_OK svg-rendu characters/robot_***_scene.svg=3ae866806eaf396a
LECTURA_OK svg-rendu characters/robot_rouge.svg=73fb7e322aed6e66
LECTURA_OK svg-rendu : 48 planches identiques à la référence
Instrumentation · svg-rendu | code 0, résultats 49, fin oui
Instrumentation · holo-webview | code 0, résultats 1, fin oui
API 31 · studio-paysage | LECTURA_OK studio-paysage : Export des trois formats avec le même texte : 9:16 720×1280 : contenu 100 % × 80 %, bas du contenu à 80 % ; 1:1 720×720 : contenu 100 % × 100 %, bas du contenu à 100 % ; 16:9 1280×720 : contenu 100 % × 100 %, bas du contenu à 100 % ;  ; 1200×675 : colonne d’icônes, panneau et scène bord à bord jusqu’à la timeline, côté du panneau réglable ; titre éditable, durée recalculée, formats 9:16/1:1/16:9 et export testés ; onglets visibles et interactions Lectura conservés ; insets latéraux, rotations, lecture et menu Plus/export vérifiés ; cinq captures du studio ; inset bas final 0 px
Instrumentation · studio-paysage | code 0, résultats 1, fin oui
API 31 · apres-mise-a-jour | LECTURA_OK mise-a-jour : brouillon et projet repliés sur Robot Lectura ; texte, audio à l’octet, pose, terminal et réglages conservés
Instrumentation · apres-mise-a-jour | code 0, résultats 1, fin oui
Instrumentation · avant-mise-a-jour | code 0, résultats 1, fin oui
Signature de mise à jour | v1.1.6 publique · même certificat, versionCode 67 → 296.
Empreinte de l’APK signé | 085ff0bcfd9083817eb760c8b47b8eac58c6bb7c5d9e9dbac51ae90f7f001ee5  Lectura.apk
Certificat APK Lectura | SHA-256 b6873c0f1a2f447163fb9af7e6f4181280b31fd1f5c45b0535993075b3dc7d8b (commit a27863e6e1f9640c4cfcc53730de760d6003ee19)
ABI et poids | ONNX et Sherpa présents en ARM64 et x86_64 ; aucun modèle vocal incorporé.
HOLO Android | 40 schémas originaux : {"Animé": 1, "Assistants IA": 3, "Bureau et logiciels": 4, "Cybersécurité": 5, "Linux": 6, "Matériel": 5, "Réseaux": 5, "Scripting": 6, "TikTok": 1, "Web": 4}
Atlas | Les 95005 SVG de l’APK correspondent à ce commit.
Personnages | Les 16 fichiers sont identiques aux sources du catalogue.
Taille réelle de l’APK signé | 125643637 octets (119.82 Mio)
```
