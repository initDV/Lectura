# APKPure — dossier de préparation Lectura Android

**Statut : brouillon, pas prêt à téléverser.** Aucun APK candidat de la version suivante n’a été téléchargé, vérifié ni testé sur appareil. Les textes FR/EN sont préparés pour le prochain paquet ; ne les associe pas à l’ancienne fiche 1.0.0 ni à un APK non inspecté.

## Référence publique et candidat

- Version Android publiée actuellement : [v1.1.6](https://github.com/initDV/Lectura/releases/tag/v1.1.6), issue du commit `44a81584eb682f0de31bee53066e5de8dd37234e`.
- APK public v1.1.6 : 71 689 122 octets · SHA-256 `5bfe618c4dc2c71b9aff3f84ca46c6bb474839119d4b8247276624ba40defbdb`.
- Un ancien artefact CI signé, run #96 (`46867946865`, commit `48d40a0578884b76b27dfe0dbe7e7b07d0fec1c2`, artefact `15596733986`), est **un candidat de travail, pas une release**. Son téléchargement a échoué par EOF et son APK n’a pas été inspecté. Il ne couvre pas non plus les modifications PWA et landing de ce dossier de travail.
- L’empreinte attendue du certificat permanent est dans [`../../android/signing-cert.sha256`](../../android/signing-cert.sha256). Le candidat doit être vérifié contre ce fichier ; ne jamais transmettre le keystore à APKPure.

Voir [Verification-APK.txt](Verification-APK.txt) et [LIRE-MOI.txt](LIRE-MOI.txt) avant toute soumission.

## Éléments prêts

- [Fiche-FR.txt](Fiche-FR.txt) et [Fiche-EN.txt](Fiche-EN.txt) : textes de présentation **brouillon pour la prochaine version**, à valider contre l’APK final.
- [icone-512.png](icone-512.png) : icône de fiche 512 × 512, dérivée du visuel officiel `app/assets/lectura-robot.webp` ; elle ne remplace pas l’icône embarquée dans l’APK.
- [bannieres/lectura-1024x500.jpg](bannieres/lectura-1024x500.jpg) : bannière facultative 1024 × 500, dérivée du visuel social officiel.
- Politique de confidentialité : <https://initdv.github.io/Lectura/privacy/>.

## Éléments manquants — bloquants

- APK final de la prochaine version, identité du paquet, `versionName`, `versionCode`, certificat et SHA-256 mesurés sur ce fichier.
- Installation/mise à jour vérifiée sur Android 12 ou ultérieur, sans désinstallation de la version précédente.
- Captures **récentes de l’APK final** dans les deux langues (01–05). Aucune capture Android n’est incluse ici. Les captures temporaires consultées ne montrent pas de version vérifiable ; l’une présente un chevauchement personnage/texte et des marqueurs Markdown bruts. Ne pas les réutiliser.
- Validation définitive des textes « nouveautés », de la catégorie et des champs demandés par le formulaire APKPure.

Les captures fournies au portail doivent provenir de l’application installée, sans retouche ni fausse interface. Vérifie les dimensions et le nombre exigés par le formulaire APKPure le jour du dépôt.
