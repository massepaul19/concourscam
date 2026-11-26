# candidature-service : rapport de vérification (itération 2)

Date : 26 novembre 2026. Contrat de référence : `contracts/openapi/candidature-service.yaml`.

Ce document dit ce qui a été **réellement testé** contre le service qui tourne en local, et ce qui reste à vérifier. Le front appelle uniquement la gateway.

## 1. Environnement de développement

| Élément | Adresse | Remarque |
|---|---|---|
| Gateway (point d'entrée du front) | `http://localhost:8090` | route `/api/candidats/**` et `/api/candidatures/**` vers le port 8082 |
| concours-service | `http://localhost:8081` | itération 1 |
| candidature-service | `http://localhost:8082` | itération 2 |
| PostgreSQL | `localhost:5433` | bases `concours_db` et `candidature_db` (même conteneur `pg-concours`) |
| Keycloak | `http://localhost:8180/realms/concourscam` | comptes de test `candidat1` (rôle candidat) et `agent1` (rôle agent) |
| MinIO, API | `http://localhost:9000` | stockage des pièces, bucket `candidatures` |
| MinIO, console | `http://localhost:9091` | **9091 et non 9001** : le port 9001 est déjà pris par mosquitto sur la machine |

Démarrage :

```bash
./scripts/conc.sh demarrer pg-concours
./scripts/conc.sh demarrer keycloak-dev      # demande le mot de passe des comptes de test
./scripts/conc.sh demarrer minio
./scripts/conc.sh demarrer concours-service
./scripts/conc.sh demarrer candidature-service
./scripts/conc.sh demarrer gateway
```

## 2. Obtenir un jeton

```bash
curl -s -d client_id=concourscam-web -d grant_type=password \
  -d username=candidat1 --data-urlencode "password=$PW" \
  http://localhost:8180/realms/concourscam/protocol/openid-connect/token | jq -r .access_token
```

À envoyer ensuite dans l'en-tête `Authorization: Bearer <jeton>`. Même chose avec `agent1` pour le rôle agent.

## 3. Tests réalisés

Tous passés par la gateway (`http://localhost:8090`). Script rejouable : `./scripts/test-candidature.sh <CONCOURS_ID> <FILIERE_ID>`.

| # | Requête | Attendu | Obtenu |
|---|---|---|---|
| 1 | `GET /api/candidats/moi` sans jeton | 401 | 401 `NON_AUTHENTIFIE` |
| 2 | même route avec le jeton agent | 403 | 403 `ACCES_REFUSE` |
| 3 | `GET /api/candidats/moi` avant création du profil | 404 | 404 `RESSOURCE_INTROUVABLE` |
| 4 | `PUT /api/candidats/moi` | 200 | 200, profil créé |
| 5 | `GET /api/candidats/moi` | 200 | 200, profil relu |
| 6 | `POST /api/candidatures` (pharmacie 2027, profil éligible) | 201 | 201, `BROUILLON`, numéro `CC-2027-000001`, 3 pièces manquantes |
| 7 | même requête une seconde fois | 409 | 409 `CANDIDATURE_EXISTANTE` |
| 8 | `GET /api/candidatures/moi` | 200 | 200, une candidature `BROUILLON` |
| 9 | `POST /api/candidatures/{id}/soumission` sans pièces | 409 | 409 `PIECES_MANQUANTES` (liste des 3 types) |
| 10 | `GET /api/candidatures/{id}` avec le jeton agent sur un brouillon | 404 | 404 |
| 11 | candidature au génie informatique avec série A | 422 | 422 `SERIE_NON_ACCEPTEE` |
| 12 | même concours avec une date de naissance en 1990 | 422 | 422 `AGE_HORS_LIMITES` |
| 13 | concours sans règle (médecine Douala) | 201 | 201, numéro `CC-2027-000002` |
| 14 | génie informatique avec profil valide (série C, né en 2008) | 201 | 201, numéro `CC-2027-000003` |

Points utiles pour le front :

- Toutes les erreurs ont le même format : `status`, `title`, `detail`, `code`, `instance`, `correlationId`, `timestamp`. Le front peut afficher `detail` tel quel et se baser sur `code` pour la logique.
- `piecesManquantes` est calculé par le serveur : ne pas le recalculer côté front.
- Un agent ne voit jamais un brouillon (404, pas 403).
- L'éligibilité est contrôlée à la **création** de la candidature, pas à la soumission.

## 4. Pas encore vérifié

- Envoi d'une pièce (`POST .../pieces`, multipart), remplacement, suppression, téléchargement. MinIO répond (200 sur son endpoint de santé) mais le service ne l'a pas encore utilisé.
- Soumission réussie (`BROUILLON` vers `SOUMISE`) et vue de l'agent sur une candidature `SOUMISE`.
- `GET /api/candidatures?concoursId=...` côté agent (liste, filtres, pagination).
- `PUT /api/candidatures/{id}` (changement de filière) et le code `FILIERE_INVALIDE`.
- Erreurs `INSCRIPTIONS_FERMEES`, `PROFIL_INCOMPLET`, `DIPLOME_NON_ACCEPTE`, `FICHIER_TROP_GROS`, `FORMAT_NON_ACCEPTE`, `TROP_DE_PIECES`.
- La gateway laisse tout passer : la vérification du jeton est faite par chaque service, pas par la gateway.

## 5. Valeurs provisoires du contrat

Pièces obligatoires (`ACTE_NAISSANCE`, `DIPLOME`, `PHOTO_IDENTITE`), taille maximale 5 Mo, formats PDF, JPEG et PNG : à valider avec le métier.
