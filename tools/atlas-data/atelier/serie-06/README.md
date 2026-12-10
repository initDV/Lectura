# Atlas Atelier · série 06

- `reperes.mjs` : figures de pratique dessinées avec les primitives Atlas, références et expressions.
- `donnees/*.jsonl` : notices sélectionnées. Une ligne par sujet ; pas d’archives tierces. Pour les API : espace de noms, propriétaire/membre, signatures, ligne de source, parfois profil syntaxique ou groupes de membres. Pour les paquets et les routes : relations et extraits de contrat structurés.
- `planches.mjs` : grammaires SVG ; `index.mjs` : ordre des familles et lots de 80 fiches maximum.

Le build ne contacte aucun fournisseur et ne lance aucun exemple. `node tools/atlas-atelier.mjs --check` compare les lots au catalogue. Pour régénérer les fichiers, écrire d’abord dans un dossier existant avec `node tools/atlas-atelier.mjs <dossier>` puis copier uniquement les lots modifiés ; les nouvelles collections sont déclarées **après `recits.json`**. L’inventaire dans les tests fixe les comptes indépendamment du manifeste du produit.

## Rejouer la consultation (facultatif)

Garder tous les téléchargements hors du dépôt. Utiliser les révisions et licences de [REFERENCES.md](../REFERENCES.md), Node.js 22, Python 3.11+ et les parseurs `tree-sitter==0.25.2`, `tree-sitter-go==0.25.0`, `tree-sitter-java==0.23.5`, `tree-sitter-typescript==0.23.2`. Le dossier de consultation doit contenir :

| Entrée | Extraction attendue |
| --- | --- |
| `termux/` | `packages/<nom>/build.sh` de Termux Packages, sans le préfixe `packages/`. |
| `github.json` | `descriptions/api.github.com/api.github.com.json` de GitHub REST OpenAPI. |
| `python/` et `pysrc/` | `Doc/library/*.rst` sous `python/` ; `Lib/` sous `pysrc/` à partir de la même archive CPython. |
| `node/` | Contenu de `@types/node@22.15.3`, sans le préfixe du dossier d’archive. |
| `go/` | Contenu de `src/` du dépôt Go. |
| `java/` | Contenu de `src/` d’OpenJDK ; notamment les `java.*/share/classes/` avec les `module-info.java`. |

```sh
python3 tools/atlas-data/atelier/serie-06/recolte/collecter.py <sources> <nouveau-dossier-de-candidats>
node tools/atlas-data/atelier/serie-06/recolte/retenir.mjs <candidats> <dossier-de-sortie-existant>
```

La sélection entrelace les espaces de noms, privilégie les bibliothèques courantes et regroupe les surcharges. Les profils quantifient des catégories syntaxiques déclarées ; ils ne copient pas de corps de fonction. Une API à la seule différence de nom ou de palette est rejetée par l’empreinte géométrique. Les choix de logiciels Termux et de routes de métadonnées sont bornés et ne décrivent aucun atelier offensif. Avant de retenir une nouvelle sélection, comparer les notices, vérifier les sources et rejouer les contrôles de rendu à 320 px et de déclenchement.
