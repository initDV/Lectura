import { atelier, a, d, dossier, fichier, g, k, ln, m, p, r, signe, croix, t, I, M, O, B, R, S, Z, F, L, P } from './dessin.mjs';

const f = atelier('defense', 'Tech', 'Cybersécurité défensive', O);
const iam = 'Contrôle et authentification', cry = 'Protection des données', supply = 'Intégrité et résilience';

export default [
  f('abac', iam, 'Autorisation par attributs (ABAC)', 'autorisation par attributs|contrôle d’accès ABAC|attribute based access control',
    'Une politique ABAC compare des attributs de la personne, de la ressource et éventuellement du contexte. Ici, seule la bonne équipe pendant le créneau autorisé peut ouvrir le dossier.',
    t(27, 87, 'Équipe = soins', B, 15) + t(27, 131, 'Dossier = soins', M, 15) + t(27, 176, 'Heure = créneau', O, 15) +
    p('M143 82h21v43h35m-56 1h56m-56 44h21v-44', L, 1.8) +
    p('M227 94l37 33-37 33-37-33z', B, 2, Z) + m(226, 133, 'ET', I, 17) +
    a(265, 127, 306, 127, M) + dossier(314, 108, M) + signe(338, 164) + m(340, 187, 'Autorisé', M, 15),
    'Les attributs satisfont ensemble la politique.',
    [g('autorisation par attributs|les attributs', [24, 68, 241, 113], [152, 81, 164, 81, 164, 126, 201, 126])]),
  f('separation', iam, 'Séparation des tâches', 'séparation des tâches de contrôle|séparation des responsabilités de validation|segregation of duties',
    'On répartit certaines actions sensibles entre personnes distinctes. Ici, l’auteur de la demande ne peut pas être son unique valideur.',
    d(75, 96, 14, Z, B) + p('M46 136v-5c0-28 58-28 58 0v5', B, 2, Z) +
    d(344, 96, 14, Z, M) + p('M315 136v-5c0-28 58-28 58 0v5', M, 2, Z) +
    m(75, 173, 'Demande', B, 15) + m(344, 173, 'Valide', M, 15) + fichier(191, 130, O) +
    p('M105 127h57v22h20m-7-5 7 5-7 5M315 127h-57v21h-21m7-5-7 5 7 5', O) +
    p('M95 83q113-36 227 0', L, 1.7) + croix(210, 66) + m(210, 198, 'Deux personnes distinctes', O, 15),
    'Une même personne ne tient pas les deux rôles.',
    [g('séparation des tâches de contrôle|personnes distinctes', [41, 64, 337, 133])]),
  f('mtls', iam, 'Authentification mutuelle TLS', 'authentification mutuelle TLS|TLS mutuel|connexion mTLS',
    'Dans ce mode TLS, le serveur s’authentifie et demande aussi une authentification au client. Chacun vérifie le certificat et la preuve cryptographique de l’autre, selon sa politique.',
    r(24, 72, 94, 29, Z, B) + r(301, 72, 94, 29, Z, M) + m(71, 92, 'Client', B, 15) + m(348, 92, 'Serveur', M, 15) +
    ln(71, 103, 71, 193, B, 1.7) + ln(348, 103, 348, 193, M, 1.7) +
    a(345, 126, 75, 126, M) + m(210, 118, 'Preuve du serveur', M, 14) + signe(89, 137, M) +
    a(75, 171, 345, 171, B) + m(210, 161, 'Preuve du client', B, 14) + signe(332, 184, B),
    'L’identité est vérifiée dans les deux directions.',
    [g('preuve du serveur', [67, 103, 284, 39], [347, 126, 76, 126]), g('preuve du client|TLS mutuel', [68, 147, 284, 46], [73, 171, 347, 171])]),
  f('limite-debit', iam, 'Limiter le débit par client', 'limitation de débit par client|limiteur de requêtes|rate limiting des requêtes',
    'Avec une fenêtre de temps et un quota par client, seules les premières requêtes passent jusqu’au quota. Dans cet exemple, le seau est remis à zéro à la fenêtre suivante.',
    p('M34 83v-9h251v9m15 0v-9h85v9', B) + m(161, 98, 'Fenêtre : 3 requêtes', B, 14) + m(343, 98, 'Suivante', B, 14) +
    ln(37, 149, 381, 149, L) + ln(292, 105, 292, 184, L, 1.5) +
    d(59, 149, 12, Z, M) + d(105, 149, 12, Z, M) + d(153, 149, 12, Z, M) + d(203, 149, 12, Z, R) + d(247, 149, 12, Z, R) + d(336, 149, 12, Z, M) +
    signe(59, 149) + signe(105, 149) + signe(153, 149) + croix(203, 149) + croix(247, 149) + signe(336, 149) +
    m(108, 184, 'Admis', M, 15) + m(226, 184, 'Refusés', R, 15) + m(336, 184, 'Admis', M, 15),
    'Les dépassements sont refusés dans cette fenêtre.',
    [g('premières requêtes|limitation de débit par client', [35, 105, 252, 83], [54, 149, 153, 149]), g('fenêtre suivante', [291, 72, 98, 116])]),
  f('sel', cry, 'Sel unique pour les mots de passe', 'sel de hachage des mots de passe|sel cryptographique du mot de passe|password hashing salt',
    'Deux comptes utilisant le même mot de passe reçoivent des sels aléatoires différents. Le sel est gardé avec l’empreinte ; l’algorithme de dérivation doit être conçu pour les mots de passe.',
    r(128, 65, 164, 33, Z, B) + m(210, 87, 'Même mot de passe', B, 16) +
    p('M209 99v22H98v34m111-34h114v34', B) + d(208, 121, 4, B) +
    d(43, 149, 12, Z, O) + m(43, 154, 'A', O, 14) + a(58, 149, 88, 149, O) +
    d(378, 149, 12, Z, P) + m(378, 154, 'B', P, 14) + a(363, 149, 334, 149, P) +
    r(60, 157, 98, 37, Z, O) + r(266, 157, 99, 37, Z, P) +
    m(109, 181, 'Empreinte A', O, 14) + m(315, 181, 'Empreinte B', P, 14),
    'Le sel différencie les entrées du calcul.',
    [g('sels aléatoires|sel de hachage des mots de passe', [29, 129, 364, 71])]),
  f('enveloppe', cry, 'Chiffrement par enveloppe', 'chiffrement par enveloppe|envelope encryption|clé de données enveloppée',
    'Une clé de données chiffre le fichier. Une clé de protection chiffre cette clé de données. On garde ensemble le fichier chiffré et la clé de données chiffrée, pas la clé de protection.',
    r(45, 112, 330, 81, F, B, 7) + p('M45 117l165 63 165-63', L, 1.3) +
    fichier(84, 117, M) + t(128, 146, 'Fichier chiffré', M, 15) +
    r(241, 131, 113, 35, Z, O) + m(297, 154, 'Clé chiffrée', O, 15) +
    p('M249 81a9 9 0 1 0 18 0 9 9 0 1 0-18 0m16 6 15 13 7-5m-13 0 7-6', O) +
    t(35, 86, 'Clé de protection', O, 16) + a(283, 105, 301, 127, O),
    'La clé de protection reste séparée du paquet.',
    [g('clé de protection|chiffrement par enveloppe', [229, 68, 128, 101], [273, 96, 289, 112, 301, 128])]),
  f('rotation', cry, 'Rotation d’une clé de chiffrement', 'rotation des clés de chiffrement|renouvellement d’une clé de stockage|encryption key rotation',
    'Après rotation, les nouvelles écritures utilisent la nouvelle clé. Les anciennes données doivent rester lisibles, le temps de conserver l’ancienne clé ou de rechiffrer ce qui doit l’être.',
    ln(37, 95, 382, 95, B) + d(204, 95, 6, O) + m(204, 80, 'Rotation', O, 15) +
    r(29, 110, 161, 32, Z, S) + r(212, 110, 179, 32, Z, M) + m(109, 133, 'Ancienne clé', S, 16) + m(301, 133, 'Nouvelle clé', M, 16) +
    p('M104 144v32h91', S) + p('M300 145v31H230', M) +
    r(195, 156, 35, 40, F, O, 4) + k(202, 181, 'v1', O, 14) + a(225, 185, 276, 195, M) + k(284, 199, 'v2', M, 14) +
    t(34, 195, 'Accès aux données v1', S, 13),
    'La rotation ne rechiffre pas à elle seule.',
    [g('rotation des clés de chiffrement|nouvelles écritures', [193, 68, 201, 77], [203, 95, 379, 95]), g('anciennes données', [31, 146, 201, 55])]),
  f('pseudonyme', cry, 'Pseudonymisation de données', 'pseudonymisation de données|remplacement par des pseudonymes|data pseudonymization',
    'On remplace un identifiant direct par un pseudonyme et on sépare la correspondance. Si la personne peut encore être réidentifiée, ces données ne sont pas anonymes.',
    r(27, 100, 115, 63, Z, B) + m(85, 118, 'Identifiant', B, 14) + m(85, 148, 'Awa', I, 20) +
    a(144, 132, 186, 132, O) + d(202, 132, 8, O) +
    p('M210 131h35V89h30m-9-5 9 5-9 5m-56 38h35v42h30m-9-5 9 5-9 5', O) +
    r(279, 68, 112, 47, Z, M) + m(335, 89, 'Étude', M, 13) + k(291, 108, 'P07', M, 15) +
    r(279, 153, 112, 48, F, P) + m(335, 172, 'Table isolée', P, 13) + k(289, 192, 'Awa → P07', P, 14),
    'Pseudonyme ne veut pas dire anonyme.',
    [g('table de correspondance|pseudonymisation de données', [194, 126, 200, 78], [210, 133, 244, 133, 244, 174, 276, 174])]),
  f('parametres', cry, 'Paramètres séparés dans une requête SQL', 'requête SQL paramétrée|paramètres liés SQL|prepared statement SQL',
    'La structure de la requête et la valeur liée sont envoyées séparément. Ici, Aïcha est une donnée pour le paramètre : elle n’est pas interprétée comme du code de requête.',
    k(30, 81, 'SELECT nom FROM contact', B, 16) + k(30, 109, 'WHERE nom =', B, 16) + r(153, 89, 44, 28, Z, O, 3) + k(169, 109, '?', O, 18) +
    r(268, 89, 118, 46, F, M, 14) + m(327, 118, 'Aïcha', M, 17) + a(264, 108, 204, 105, M) +
    p('M37 122v58h209', B) + p('M174 122v34h79m-7-5 7 5-7 5', O) +
    r(257, 147, 126, 47, Z, B) + m(320, 176, 'Moteur SQL', I, 16),
    'Une valeur liée ne change pas la syntaxe.',
    [g('requête SQL paramétrée|la valeur liée', [146, 85, 245, 57], [264, 108, 200, 105])]),
  f('sbom', supply, 'Nomenclature logicielle (SBOM)', 'nomenclature logicielle SBOM|inventaire SBOM|software bill of materials',
    'Une SBOM inventorie les composants d’une version, éventuellement leurs dépendances. Elle aide à savoir si un composant concerné est présent ; elle ne prouve pas l’absence de défaut.',
    r(32, 83, 104, 99, Z, M, 9) + p('M47 110h72v42H47zM47 110l36 17 36-17m-36 17v25', M) + m(84, 172, 'Version 2', M, 16) +
    p('M137 129h35v-51h35m-35 51h35m-35 0v47h91', B) +
    dossier(213, 65, B) + t(272, 93, 'Lib A · 1.4', B, 15) +
    dossier(213, 109, O) + t(272, 136, 'Lib B · 2.0', O, 15) +
    dossier(270, 154, P) + t(330, 179, 'C · 3.2', P, 15) + p('M242 146v26h24', O, 1.4),
    'Un inventaire daté, pas un verdict de sécurité.',
    [g('nomenclature logicielle SBOM|les dépendances', [146, 62, 246, 134], [140, 129, 172, 129, 172, 79, 212, 79])]),
  f('provenance', supply, 'Provenance d’un artefact compilé', 'attestation de provenance logicielle|provenance d’un artefact compilé|provenance de build',
    'Une attestation de provenance relie un artefact aux entrées et au processus déclarés. Le vérificateur compare ces éléments à sa politique et lie l’attestation à l’empreinte de l’artefact.',
    fichier(34, 77, B) + fichier(46, 87, O) + m(69, 154, 'Sources', O, 14) +
    a(87, 111, 139, 111, B) + p('M144 87h87l15 23-15 23h-87l-16-23z', M, 2, Z) + m(187, 116, 'Build', M, 15) +
    a(248, 110, 291, 110, M) + p('M298 88h88v46h-88zM298 88l44 20 44-20m-44 20v26', B, 1.9, Z) +
    p('M185 135v24H78v-7m107 7h159v-22', P) + r(105, 166, 209, 29, Z, P) + m(210, 185, 'Attestation : entrées + sortie', P, 14),
    'On vérifie ce que l’attestation affirme.',
    [g('attestation de provenance logicielle|empreinte de l’artefact', [73, 132, 276, 68], [187, 158, 345, 158, 345, 136])]),
  f('restauration', supply, 'Épreuve de restauration isolée', 'test de restauration isolée|exercice de restauration de sauvegarde|vérifier une restauration de sauvegarde',
    'On restaure une copie dans un environnement isolé puis on mesure l’intégrité et la durée. Le service de production n’est pas remplacé pendant l’exercice.',
    p('M30 94c0-20 82-20 82 0v44c0 19-82 19-82 0zM30 94c0 20 82 20 82 0m-82 21c0 20 82 20 82 0', O, 2, Z) + m(72, 170, 'Copie', O, 14) +
    a(113, 121, 168, 121, M) + p('M171 78h147v116H171zm12 13h122v90H183z', M, 1.8) +
    signe(205, 118) + t(220, 123, 'Intégrité', M, 15) + d(205, 149, 10, F, B) + p('M205 140v10h6', B) + t(222, 155, 'Durée', B, 15) +
    ln(338, 84, 338, 191, L, 1.3) + d(367, 120, 14, Z, L) + croix(367, 120, S) + m(368, 168, 'Prod.', S, 14),
    'Une copie seule ne garantit pas la restauration.',
    [g('test de restauration isolée|restaure une copie', [110, 73, 215, 124], [115, 121, 171, 121, 204, 121])]),
];
