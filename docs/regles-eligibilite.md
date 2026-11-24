# Règles d'éligibilité

> **Brouillon à valider avec le métier.** Les valeurs ci-dessous sont des propositions, pas des règles officielles. Chaque ligne marquée « à valider » doit être confirmée par un responsable de concours avant d'être codée.

## 1. Principe

Chaque concours définit **ses propres règles**. Elles sont saisies dans `concours-service` (rien n'est écrit en dur dans le code) et appliquées par `candidature-service` au moment de l'inscription. Un candidat qui ne remplit pas une règle est bloqué avec un message qui dit laquelle.

## 2. Les règles paramétrables

| Règle | Exemple | Statut |
|---|---|---|
| Âge minimum et maximum | 17 ans minimum, 30 ans maximum | à valider |
| Date de référence de l'âge | Au 31 décembre de l'année du concours | à valider |
| Diplôme exigé | Baccalauréat, GCE Advanced Level, BTS, Licence | à valider |
| Séries ou spécialités acceptées | Bac C, D, E, TI pour une école d'ingénieurs | à valider |
| Filières ouvertes | Chaque filière a ses propres conditions | à valider |
| Année d'obtention du diplôme | Moins de 3 ans, si l'établissement le demande | à valider |
| Nationalité | Camerounaise, ou ouverte aux étrangers | à valider |
| Nombre de tentatives | Limite éventuelle pour un même concours | à valider |

Un concours peut laisser une règle vide, ce qui veut dire « pas de condition ».

## 3. Les contrôles automatiques

| Contrôle | Quand | Effet |
|---|---|---|
| Âge calculé depuis la date de naissance | À l'inscription | Refus avec message clair |
| Diplôme et série dans la liste acceptée | À l'inscription | Refus avec message clair |
| Candidat déjà inscrit au même concours | À l'inscription | Refus (un candidat, une candidature par concours) |
| Pièce déjà utilisée par un autre candidat | À l'instruction | Alerte à l'agent, qui décide |
| Pièces obligatoires fournies | À l'instruction | Dossier incomplet, le candidat est prévenu |

L'âge, le diplôme et la série sont **déclarés** par le candidat : les contrôles automatiques vérifient la cohérence, mais c'est l'**agent** qui vérifie les pièces à l'instruction.

## 4. Où la règle est appliquée

    Candidat remplit le formulaire
        -> candidature-service demande les règles à concours-service (REST)
        -> contrôle automatique
        -> OK : dossier créé / KO : refus avec le code de la règle non respectée

Le refus renvoie une erreur au format du contrat, avec un `code` stable que le front peut lire (par exemple `AGE_HORS_LIMITES`). La liste des codes sera dans `contracts/openapi/candidature-service.yaml`.

## 5. Questions à poser au métier

1. Les règles sont-elles les mêmes pour tous les établissements, ou chaque concours a-t-il les siennes ? (La proposition ci-dessus suppose la deuxième option.)
2. Quelle est la liste exacte des diplômes et des séries à proposer dans le formulaire ?
3. Les candidats du système anglophone (GCE) et francophone (Baccalauréat) ont-ils des règles distinctes ?
4. Peut-on accorder une **dérogation** à un candidat hors règles ? Qui la valide, et comment on la trace ?
5. Un dossier rejeté peut-il être contesté (recours) ?
