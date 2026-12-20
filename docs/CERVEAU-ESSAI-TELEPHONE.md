# Cerveau — pré-version Android de test

Pour un essai sur le Redmi Note 11 Pro (Android 16, ROM personnalisée). Le Cerveau est **éteint par défaut** et ce kit ne publie rien.

## Ce que contient le kit

- `Lectura-Cerveau-Essai.apk` : paquet `io.github.initdv.lectura.cerveau`. Il s’installe à côté de Lectura, sans la remplacer.
- `SHA256SUMS`, `CANDIDAT.txt` : commit, empreinte du certificat de test, lien vers le run.
- Signé avec une **clé de test jetable**, créée pour ce run. Ce n’est pas la clé permanente : ne pas distribuer cet APK.

## 1. Installer

1. Télécharger l’artefact `Lectura-Cerveau-Essai` depuis la page du run CI (section *Artifacts*). Il faut un compte qui a accès au dépôt.
2. Sur le PC : `sha256sum -c SHA256SUMS` doit afficher « OK » pour l’APK.
3. Copier l’APK sur le téléphone, l’ouvrir, et autoriser l’installation depuis ce gestionnaire. Ou : `adb install Lectura-Cerveau-Essai.apk`.
4. La clé change à chaque build : pour installer un build plus récent, **désinstaller d’abord**. Cela efface le modèle importé (il faudra l’importer à nouveau).

## 2. Obtenir le modèle

L’application ne télécharge rien : la source de téléchargement n’est pas publiée (la Release reste un brouillon). Les deux fichiers se trouvent dans la Release **brouillon** `cerveau-e5-small-6a0d452` du dépôt. Il faut un compte qui y a accès.

| Fichier | SHA-256 attendu |
|---|---|
| `model_qint8_avx512_vnni.onnx` | `dd476dd0c2514e9b9be83aeb3853fac0763e0bdf4a71645407587d77c48a2d88` |
| `tokenizer.json` | `0b44a9d7b51c3c62626640cda0e2c2f70fdacdc25bbbd68038369d14ebdf4c39` |

Vérifier le SHA-256 sur le PC, puis copier les deux fichiers sur le téléphone.

Dans Lectura : **Réglages**, carte **« Cerveau (analyse locale) »**, bouton **« Importer un fichier téléchargé… »**, puis choisir un fichier. L’application reconnaît chacun par son SHA-256 et refuse tout autre fichier. Faire les deux imports. Ensuite, l’état affiche « Installé et vérifié. Éteint. ».

## 3. Mesurer (n’active rien)

Sur la même carte, **« Mesurer (diagnostic, n’active rien) »** (visible une fois les fichiers installés) charge le modèle, encode 20 textes de référence, calcule un top-3 de diagnostic entre ces textes, puis affiche un résumé avec **Copier**.

Le résumé donne : premier chargement, médiane de l’encodage, médiane du top-3, pic de mémoire, température de la batterie, résultat de l’autocontrôle des vecteurs.

Le journal (**« Garder un journal local »**, éteint par défaut) reçoit le même détail, en JSON, avec le texte des phrases de référence. Ce journal ne contient pas de texte personnel.

## 4. Activer : pas encore possible

Activer le Cerveau refuse tant que les vecteurs de référence produits sur PC ne sont pas intégrés au kit. Ce refus est voulu : sans vecteurs, l’autocontrôle ne peut pas réussir. Le message indique « autocontrôle des vecteurs ». Il ne s’agit pas d’un bug.

Quand l’autocontrôle réussit, l’interrupteur reste allumé. Rien n’est encore branché : les placements ne changent pas.

## 5. Ce qu’il faut renvoyer

- Le résumé copié pour chaque mesure (ou l’export du journal).
- Le modèle exact du téléphone, la RAM (6 ou 8 Go), la version Android et le nom de la ROM.
- Si un échec apparaît : le message affiché, à l’identique.

## Limites connues

- **Top-3** : mesuré seulement entre les 20 textes de référence, pas sur l’index réel des fiches (il n’est pas encore construit sur le téléphone). La latence réelle sur l’index sera plus élevée.
- **Température** : celle de la batterie uniquement. Les zones du processeur ne sont pas lues.
- **Mémoire** : pic de mémoire résidente depuis le lancement de l’application (VmHWM) et tas natif alloué. Les deux comprennent le moteur ONNX.
- **Comportement ARM du modèle quantifié** : non vérifié. La CI teste ONNX Runtime sur x86_64 et l’APK pour arm64-v8a, mais aucune mesure n’a été faite sur ce téléphone.
- **Pas de téléchargement** dans l’application tant que la Release n’est pas publiée.
