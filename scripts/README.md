# Scripts

Tous se lancent depuis la racine du projet : `./scripts/<nom>.sh`.

## Au quotidien

| Script | Rôle | Commande |
|---|---|---|
| `dev-service.sh` | Lance un service (ou la gateway) dans un conteneur, avec rechargement automatique. Les logs restent à l'écran : un terminal par service. | `./scripts/dev-service.sh concours-service` |
| `dev-reload.sh` | Après une modification du code, recompile dans le conteneur de dev. Le service redémarre seul. Demande que `dev-service.sh` tourne déjà. | `./scripts/dev-reload.sh concours-service` |
| `vitrine-up.sh` | Ouvre le tunnel SSH qui expose la gateway (8090) et Keycloak (8180) locaux sur le VPS. Le dev front appelle alors `https://concourscam.services-ztf.com`. Se reconnecte seul. Arrêt : `Ctrl+C`. | `./scripts/vitrine-up.sh` |
| `dev-up.sh` | Lance le socle avec `docker compose`. Avec `apps`, lance aussi les services. Crée `.env` à partir de `.env.example` s'il manque. | `./scripts/dev-up.sh` ou `./scripts/dev-up.sh apps` |
| `dev-down.sh` | Arrête ce que `dev-up.sh` a lancé. Avec `--volumes`, efface aussi les données. | `./scripts/dev-down.sh` |

## À lancer une seule fois (bonne connexion)

| Script | Rôle |
|---|---|
| `pull-images.sh` | Télécharge les images Docker du socle et les images de base pour construire les services. |
| `pull-deps.sh` | Télécharge toutes les dépendances (Maven, npm, Flutter) sans compiler. À lancer après `pull-images.sh`. |
| `init-concourscam.sh` | Génère l'arborescence vide du projet. Ne remplace jamais un fichier déjà rempli. |

## Organisation GitHub (relançables)

| Script | Rôle |
|---|---|
| `create-issues.sh` | Crée les étiquettes, le tableau GitHub Projects et les tâches. Une tâche déjà créée (même titre) est ignorée. |
| `organize-issues.sh` | Range les tâches dans des jalons, un par itération. |
| `reorganiser-taches.sh` | Range les tâches comme `docs/guide-programmation.md` : une étape par itération, avec les pistes Contrat, Backend, Front, DevOps et Intégration. |

## Vides pour l'instant

`build-all.sh`, `k8s-apply.sh` et `tag-session.sh` sont à écrire.

## Démarrer une session de travail sur `concours-service`

`concours-service` a besoin d'une base PostgreSQL sur le port **5433**. Elle se crée une seule fois :

```bash
docker run -d --name pg-concours -p 5433:5432 \
  -e POSTGRES_USER=concours -e POSTGRES_PASSWORD=concours -e POSTGRES_DB=concours_db \
  -v pg-concours:/var/lib/postgresql/data postgres:16
```

Ensuite, à chaque session :

1. `docker start pg-concours` (si la base est arrêtée).
2. Terminal 1 : `./scripts/dev-service.sh concours-service`. Attendre `Started ConcoursApplication`.
3. Terminal 2 : `./scripts/dev-service.sh gateway`.
4. Terminal 3, seulement si le dev front doit appeler tes routes : `./scripts/vitrine-up.sh`.
5. Vérifier : `curl -s "http://localhost:8090/api/etablissements?size=1"` doit renvoyer du JSON.
6. Après chaque modification d'un fichier `.java` : `./scripts/dev-reload.sh concours-service`.

Pour arrêter : `Ctrl+C` dans chaque terminal, puis `docker stop pg-concours`.

## Keycloak de développement et jetons

Les routes d'écriture exigent un jeton Keycloak avec le rôle `agent` (sans jeton : 401, autre rôle : 403).

| Script | Rôle |
|---|---|
| `keycloak-dev.sh` | Démarre Keycloak (port 8180, base jetable) avec le realm `concourscam` (`infra/keycloak/`) et crée deux comptes de test, `candidat1` et `agent1`, avec le mot de passe saisi. Le démarrage prend 1 à 2 minutes. Arrêt : `docker stop keycloak-dev`. |

Obtenir un jeton :

```bash
read -r -s -p "Mot de passe : " PW; echo
TOKEN=$(curl -s -d client_id=concourscam-web -d grant_type=password -d username=agent1 -d password="$PW" \
  http://localhost:8180/realms/concourscam/protocol/openid-connect/token \
  | python3 -c 'import sys,json;print(json.load(sys.stdin)["access_token"])')
curl -H "Authorization: Bearer $TOKEN" http://localhost:8090/api/concours
```

**Avant d'ouvrir le tunnel** : le tunnel expose aussi Keycloak. Les comptes de test seraient alors utilisables depuis Internet : utiliser un mot de passe long, ou arrêter Keycloak.
