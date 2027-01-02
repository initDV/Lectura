# Comparaison top-3 (CI) : code Android contre PC

Phrases : 20 · modèle `dd476dd0…` · index `22d67423…`

## Code Android contre PC (mêmes vecteurs)

- top-1 différent : 0 / 20
- top-3 dans un autre ordre : 0
- top-3 avec d’autres fiches : 0
- écart de score max (top-3) : 8.591e-08
- écart top1-top2 max : 7.239e-08 · écart « proches du top1 » max : 0

## Bruit numérique PC (variantes ONNX contre la session de référence)

| variante | cos min | écart composante max | top-3 ordre différent | top-3 ensemble différent | écart score top1 max |
|---|---|---|---|---|---|
| threads1 | 0.99999982 | 0.000e+00 | 0 | 0 | 0.000e+00 |
| threads4 | 0.99999982 | 0.000e+00 | 0 | 0 | 0.000e+00 |
| opt-basic | 0.99651325 | 1.458e-02 | 9 | 3 | 1.101e-02 |
| opt-off | 0.99651325 | 1.458e-02 | 9 | 3 | 1.101e-02 |
| config-telephone | 0.99999982 | 0.000e+00 | 0 | 0 | 0.000e+00 |

## Détail par phrase

| id | PC top-3 | Android top-3 | score top1 | gap | proches |
|---|---|---|---|---|---|
| ref-001 | cpu-025-pipeline-isometrique > cpu-026-conflit-structurel > cpu-024-cycle-instruction | cpu-025-pipeline-isometrique > cpu-026-conflit-structurel > cpu-024-cycle-instruction | 0.8474 | 0.0004 | 8 |
| ref-002 | info-051-processus-etats > info-011-algorithme-sequence > cpu-026-conflit-structurel | info-051-processus-etats > info-011-algorithme-sequence > cpu-026-conflit-structurel | 0.8420 | 0.0069 | 5 |
| ref-003 | cpu-024-cycle-instruction > info-011-algorithme-sequence > info-051-processus-etats | cpu-024-cycle-instruction > info-011-algorithme-sequence > info-051-processus-etats | 0.8443 | 0.0027 | 6 |
| ref-004 | info-011-algorithme-sequence > cpu-024-cycle-instruction > cpu-061-bus-address-data-control | info-011-algorithme-sequence > cpu-024-cycle-instruction > cpu-061-bus-address-data-control | 0.8527 | 0.0006 | 13 |
| ref-005 | cpu-036-ligne-cache-localite > cpu-035-cache-miss-isometrique > cpu-038-succes-defaut-latence | cpu-036-ligne-cache-localite > cpu-035-cache-miss-isometrique > cpu-038-succes-defaut-latence | 0.8431 | 0.0014 | 3 |
| ref-006 | cpu-036-ligne-cache-localite > cpu-035-cache-miss-isometrique > info-056-pagination | cpu-036-ligne-cache-localite > cpu-035-cache-miss-isometrique > info-056-pagination | 0.8339 | 0.0008 | 4 |
| ref-007 | cpu-035-cache-miss-isometrique > cpu-038-succes-defaut-latence > cpu-036-ligne-cache-localite | cpu-035-cache-miss-isometrique > cpu-038-succes-defaut-latence > cpu-036-ligne-cache-localite | 0.8262 | 0.0015 | 6 |
| ref-008 | cpu-036-ligne-cache-localite > cpu-035-cache-miss-isometrique > cpu-038-succes-defaut-latence | cpu-036-ligne-cache-localite > cpu-035-cache-miss-isometrique > cpu-038-succes-defaut-latence | 0.8556 | 0.0004 | 4 |
| ref-009 | info-049-compilateur-interprete > cpu-024-cycle-instruction > cpu-045-ordonnanceur-migration-thread | info-049-compilateur-interprete > cpu-024-cycle-instruction > cpu-045-ordonnanceur-migration-thread | 0.8628 | 0.0211 | 1 |
| ref-010 | info-049-compilateur-interprete > info-069-document-store > cpu-024-cycle-instruction | info-049-compilateur-interprete > info-069-document-store > cpu-024-cycle-instruction | 0.8482 | 0.0180 | 1 |
| ref-011 | info-049-compilateur-interprete > cpu-024-cycle-instruction > cpu-045-ordonnanceur-migration-thread | info-049-compilateur-interprete > cpu-024-cycle-instruction > cpu-045-ordonnanceur-migration-thread | 0.8586 | 0.0219 | 1 |
| ref-012 | info-049-compilateur-interprete > cpu-024-cycle-instruction > cpu-045-ordonnanceur-migration-thread | info-049-compilateur-interprete > cpu-024-cycle-instruction > cpu-045-ordonnanceur-migration-thread | 0.8759 | 0.0242 | 1 |
| ref-013 | info-071-git-commits > info-072-git-branches > cpu-026-conflit-structurel | info-071-git-commits > info-072-git-branches > cpu-026-conflit-structurel | 0.8586 | 0.0297 | 1 |
| ref-014 | info-071-git-commits > info-072-git-branches > info-081-authentification | info-071-git-commits > info-072-git-branches > info-081-authentification | 0.8555 | 0.0314 | 1 |
| ref-015 | info-071-git-commits > info-081-authentification > info-051-processus-etats | info-071-git-commits > info-081-authentification > info-051-processus-etats | 0.8516 | 0.0269 | 1 |
| ref-016 | info-071-git-commits > info-072-git-branches > info-054-commutation-contexte | info-071-git-commits > info-072-git-branches > info-054-commutation-contexte | 0.8852 | 0.0320 | 1 |
| ref-017 | net-041-tls-et-canal-chiffre > net-042-certificat-et-chaine-de-confiance > info-076-ci-pipeline | net-041-tls-et-canal-chiffre > net-042-certificat-et-chaine-de-confiance > info-076-ci-pipeline | 0.8510 | 0.0199 | 1 |
| ref-018 | net-041-tls-et-canal-chiffre > net-042-certificat-et-chaine-de-confiance > info-076-ci-pipeline | net-041-tls-et-canal-chiffre > net-042-certificat-et-chaine-de-confiance > info-076-ci-pipeline | 0.8395 | 0.0099 | 2 |
| ref-019 | net-041-tls-et-canal-chiffre > info-081-authentification > net-042-certificat-et-chaine-de-confiance | net-041-tls-et-canal-chiffre > info-081-authentification > net-042-certificat-et-chaine-de-confiance | 0.8445 | 0.0135 | 1 |
| ref-020 | net-041-tls-et-canal-chiffre > net-042-certificat-et-chaine-de-confiance > info-081-authentification | net-041-tls-et-canal-chiffre > net-042-certificat-et-chaine-de-confiance > info-081-authentification | 0.8600 | 0.0114 | 1 |
