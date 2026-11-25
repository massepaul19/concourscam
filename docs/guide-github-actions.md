# Guide GitHub Actions

Ce guide explique ce que fait chaque workflow de ConcoursCam et comment le lancer, le suivre et le dépanner **depuis le terminal**, avec l'outil `gh`. Pour le tunnel et le VPS, voir `guide-ci-tunnel.pdf`.

## 1. Les workflows

Les fichiers sont dans `.github/workflows/`.

| Workflow | Fichier | Se lance quand | Ce qu'il fait |
|---|---|---|---|
| CI | `ci.yml` | chaque push, chaque pull request | Back-end (`mvn test`), contrats OpenAPI (Spectral, informatif), `docker compose config` |
| Web | `web.yml` | changement dans `web/` | `npm ci`, lint, build ; sur `main`, copie vers `/var/www/concourscam` du VPS |
| Mobile | `mobile.yml` | changement dans `mobile/` | `flutter analyze`, Flutter web, APK ; sur `main`, copie vers `/m/` et `/downloads/` du VPS |
| Images Docker | `images.yml` | push sur `main` (dans `services/`) | Construit les 7 images et les publie sur `ghcr.io` |

Les quatre peuvent aussi être lancés à la main (`workflow_dispatch`).

> **Un workflow vert ne veut pas toujours dire « construit ».** Web, Mobile et Images sautent leurs étapes tant que `web/package.json`, `mobile/pubspec.yaml` ou le `Dockerfile` du service est **vide**. Pour lister les fichiers encore vides :
>
>     find web/package.json mobile/pubspec.yaml services/*/Dockerfile -size 0

## 2. Prérequis

- `gh` installé et connecté : `gh auth status` doit afficher `Logged in`.
- Les droits `repo` et `workflow` sur le jeton (et `project` pour le tableau).
- Les secrets du dépôt `VPS_HOST`, `VPS_PORT`, `VPS_USER`, `VPS_SSH_KEY` : `gh secret list`.

Dans le dossier du projet, `gh` reconnaît le dépôt tout seul. Ailleurs, ajouter `-R massepaul19/concourscam`.

## 3. Lancer un workflow

    gh workflow list                          # les workflows et leur état
    gh workflow run ci.yml                    # lancer la CI sur la branche par défaut
    gh workflow run ci.yml --ref ma-branche   # sur une autre branche
    gh workflow run web.yml                   # reconstruire et redéployer le web
    gh workflow run mobile.yml                # Flutter web et APK
    gh workflow run images.yml                # reconstruire les images Docker

Un push de code lance déjà les workflows concernés, tout seul. Un lancement manuel sert surtout à refaire un déploiement sans nouveau commit.

> Le déploiement sur le VPS (web, mobile) ne se fait que depuis la branche **main**. Lancé depuis une autre branche, le workflow construit et teste, mais ne déploie pas.

## 4. Suivre l'exécution

    gh run list -L 5                          # les 5 dernières exécutions
    gh run list -w Web -L 3                   # seulement le workflow « Web »
    gh run watch                              # choisir une exécution en cours et la suivre
    gh run view <id>                          # le détail d'une exécution
    gh run view <id> --log                    # tout le journal
    gh run view <id> --log-failed             # seulement les étapes en échec

L'identifiant `<id>` est le nombre de la colonne ID de `gh run list`. Pour suivre la dernière exécution lancée :

    gh run watch $(gh run list -L 1 --json databaseId --jq '.[0].databaseId')

## 5. Relancer, annuler, récupérer le résultat

    gh run rerun <id>                         # tout relancer
    gh run rerun <id> --failed                # relancer seulement ce qui a échoué
    gh run cancel <id>                        # annuler une exécution en cours
    gh run download <id> -n concourscam-apk   # télécharger l'APK produit
    gh workflow disable images.yml            # mettre un workflow en pause
    gh workflow enable images.yml             # le réactiver

Éviter de lancer la CI pour un simple changement de document : ajouter `[skip ci]` dans le message du commit.

## 6. Les secrets

    gh secret list                            # noms des secrets (jamais leurs valeurs)
    gh secret set VPS_HOST -b "62.171.144.139"
    gh secret set VPS_SSH_KEY < ~/.ssh/concourscam_deploy

Une valeur ne peut pas être relue : pour la changer, on la remet avec `gh secret set`. Aucun secret ne s'écrit dans un fichier du dépôt.

## 7. Dépannage

| Symptôme | Cause probable | Solution |
|---|---|---|
| `EJSONPARSE` dans le workflow Web | `web/package.json` vide ou invalide | Remplir le fichier, ou vérifier le JSON |
| Web ou Mobile vert, mais rien sur le VPS | Fichier vide (étapes sautées), ou branche différente de `main` | `find ... -size 0` ; lancer depuis `main` |
| `Permission denied (publickey)` au déploiement | Clé non installée sur le VPS, ou `chmod g-w ~` oublié | Voir `guide-ci-tunnel.pdf`, section 2 |
| `Host key verification failed` | Mauvais `VPS_HOST` ou `VPS_PORT` | `gh secret set` avec l'IP du VPS et le port 2217 |
| Images : `denied` à la publication | Droit `packages: write` manquant | Vérifier `permissions` dans `images.yml` |
| `gh : missing required scopes` | Jeton `gh` incomplet | `gh auth refresh -s workflow,project,read:project` |
| `error connecting to api.github.com` | Connexion instable | Relancer la commande |
| La CI s'annule toute seule | Un push plus récent sur la même branche | Normal (`concurrency`) |

## 8. Modifier un workflow

1. Modifier le fichier dans `.github/workflows/`.
2. Vérifier la syntaxe avant le push : `npx --yes @action-validator/cli .github/workflows/*.yml` (facultatif).
3. Commit et push : le workflow modifié se lance et sert de test.
4. En cas d'échec, `gh run view --log-failed` donne la cause.
