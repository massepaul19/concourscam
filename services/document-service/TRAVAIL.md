# document-service : fiche de travail (itération 6)

**Mission** : pièces justificatives (reprises de candidature-service), photo d'identité normalisée, détection des pièces dupliquées, convocation PDF avec QR code.

Port **8088**. Base **document_db**, fichiers dans MinIO. Branche : `feature/document-service`.

## 1. Démarrer

Prérequis : Git, Docker, Java 21, Maven, accès au dépôt. Prévoir une bonne connexion la première fois.

    git clone https://github.com/massepaul19/concourscam.git
    cd concourscam
    git checkout -b feature/document-service
    cd services/document-service
    ./lancer.sh                # démarre la base puis le service (Ctrl+C pour arrêter)
    ./verifier.sh              # dans un autre terminal : deux lignes « ok » attendues

MinIO : `../../scripts/conc.sh demarrer minio`. Appeler le service directement sur http://localhost:8088.

## 2. À lire

1. `contracts/openapi/document-service.yaml` (gelé : toute remarque va à l'architecte)
2. `contracts/events/candidat.affecte.json`
3. Les pièces existantes dans `services/candidature-service/` (code à reprendre, mêmes URL)

## 3. À trancher avec l'architecte avant le TODO 3

Pour ajouter ou retirer une pièce, il faut savoir si la candidature appartient au candidat et si elle est encore en brouillon. Ces données sont dans candidature-service. Ne pas choisir seul.

## 4. TODO, dans l'ordre

Chaque TODO est marqué dans le code par un commentaire `TODO n` (`grep -rn "TODO" src`). Les routes pas encore faites répondent 501 (401 sans jeton) : c'est normal.
Le pom.xml n'a pas encore MinIO, PDFBox, ZXing ni Tika : les ajouter au besoin.

| N° | Niveau | Quoi |
|---|---|---|
| 1 | facile | Remplacer `V1__document.sql` (modèle vide) : tables des pièces et des empreintes |
| 2 | moyen | Reprendre le stockage MinIO et l'ajout, la liste, le retrait et le téléchargement des pièces (mêmes URL, mêmes erreurs) |
| 3 | moyen | Vérifier propriétaire et statut de la candidature (voir section 3) |
| 4 | difficile | Normaliser la photo d'identité (erreur 400 `PHOTO_INUTILISABLE`) |
| 5 | moyen | Calculer l'empreinte SHA-256 de chaque pièce et `GET /api/documents/concours/{concoursId}/doublons` |
| 6 | moyen | Écouter `candidat.affecte` (Kafka) : mémoriser centre, salle, place, date |
| 7 | difficile | Générer la convocation PDF avec QR code (le QR contient le `candidatureId`) |
| 8 | facile | `GET /api/candidatures/{id}/convocation` (404 `CONVOCATION_INDISPONIBLE` sans affectation) |

## 5. Règles

- Formats PDF, JPEG, PNG ; 5 Mo au maximum ; une pièce par type, sauf `AUTRE` (5).
- Ne rien supprimer dans candidature-service : l'architecte bascule la route de la gateway.
- Chaque route vérifie le rôle indiqué dans le contrat.
- Ne jamais modifier une migration déjà poussée : créer V2__...

## 6. Envoyer son travail

Un petit commit par TODO.

    git add services/document-service
    git commit -m "document-service : <ce que tu as fait>"
    git push origin feature/document-service

## 7. Terminé quand

- [ ] `mvn -q verify` passe
- [ ] le contrat est respecté
- [ ] les rôles sont vérifiés
- [ ] la convocation PDF s'ouvre et son QR code se lit
