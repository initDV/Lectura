# Note pour l’autre agent : bouche d’Aïcha (fermeture sur le son)

**Changement :** la fermeture de bouche sur les consonnes b, p et la ponctuation (`. ! ? … , ; :`) est maintenant ancrée sur le son réel. Le m reste une fermeture franche, sans plancher.

**Fichiers touchés**
- Web : `src/modules/aicha/mouth.js` (`planBouche`, `boucheA`, `enveloppeAudio`, `analyserAudioAicha`, constantes `FERMETURE_FRAC = .35`, `FERMETURE_MAX = .8`, drapeau `ferme`).
- Android : `android/src/io/github/initdv/lectura/AichaMouth.java` (`Phone.closed`, `atTime` avec plancher, `PcmLevel`).
- Tests : `tests/aicha-bouche-fermeture.test.js` (4 tests). Les cinq fichiers `tests/aicha*.test.js` passent (121/121).

**Cause trouvée :** les fenêtres de phonèmes étaient réparties par poids fixes sur la durée de chaque segment, sans ancrage au son. Sur 29 fermetures, 22 tombaient sur un creux du son et 28 sur un son audible.

**Invariant à garder :** le web et le Java doivent donner les mêmes ouvertures. Vérifié sur 450 points, écart 0. Toute modification de l’un doit être reportée sur l’autre, et le harnais de comparaison doit être relancé.

**Effet mesuré (WAV d’essai `artifacts/video-telephone/essai-atlas.wav`) :** trames fermées sur son audible 45 → 11 ; mouvement moyen 0,229 → 0,226.

**Limites connues :** 11 fermetures restantes à niveau modéré ou à l’entrée d’une phrase. Pas de comparaison image par image sur un export réel à ce jour. Ne pas revenir à une bouche qui bouge trop (décision de l’utilisateur).
