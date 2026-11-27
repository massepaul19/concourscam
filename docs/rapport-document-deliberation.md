# Rapport : document-service et deliberation-service

Auteur : MASSE MASSE Paul-Basthylle
Date : 27 novembre 2026

## 1. Résumé

Les deux services démarrent et fonctionnent. `deliberation-service` est validé par 79 vérifications
automatiques (`scripts/test/deliberation.sh`). `document-service` normalise désormais la photo d'identité.
Deux éléments sont reportés faute de connexion stable : Kafka et la détection de visage OpenCV.

## 2. document-service

**Fait**
- Photo d'identité (`PHOTO_IDENTITE`) : refus si le fichier n'est pas une image ou si elle est trop petite
  (minimum 200 x 250 px), avec le code `PHOTO_INUTILISABLE`.
- Normalisation : recadrage centré au format 35 x 45 mm (413 x 531 px), fond blanc, export JPEG.
- La colonne `normalisee` de la table `piece` est renseignée à `true` pour les photos normalisées.
- Réalisé avec le JDK seul (`NormalisateurPhoto.java`), sans bibliothèque externe.

**Provisoire**
- La détection de visage retourne toujours `true` : une photo sans visage est donc acceptée.

**Reporté**
- OpenCV : modèle `haarcascade_frontalface_default.xml` (environ 1 Mo), dépendance `org.openpnp:opencv`
  dans le pom.xml de document-service, remplacement de la méthode `contientVisage`. À faire quand la
  connexion le permet ; vérifier alors le chargement de la bibliothèque native dans le conteneur Docker.

## 3. deliberation-service (port 8084)

**Fait**
- Épreuves et quotas par filière.
- Enregistrement des copies avec numéro anonyme (format A-0457), sans lien avec le numéro de candidature.
  Aucune réponse destinée à un correcteur ne contient le numéro de candidature.
- Double correction : notes au pas de 0,25 ; un correcteur ne peut pas corriger deux fois la même copie.
  Écart de 3 points au plus : moyenne des deux notes ; au-delà : arbitrage du président du jury.
- Calcul du classement : moyennes pondérées, classement par filière, décisions ADMIS, LISTE_ATTENTE, REFUSE.
- Clôture irréversible : après la clôture, plus de modification des épreuves, quotas, copies ni du calcul.
- Résultats définitifs, réservés au rôle `service`.
- Rôles : agent, surveillant, correcteur, président du jury, service.

**Tests** : 79 vérifications OK (accès, quotas, épreuves, anonymat, corrections, arbitrage, calcul, clôture).
Comptes de test ajoutés à `scripts/keycloak-dev.sh` : correcteur1, correcteur2, president1.

## 4. Valeurs provisoires à faire valider par l'architecte

Le contrat ne les fixe pas :
- Liste d'attente : 25 % des places (d'après l'exemple du contrat : 120 admis, 30 en attente).
- Candidat absent à toutes les épreuves : non classé.
- Copie manquante pour une épreuve : note de 0.
- Ex æquo : note de l'épreuve la plus pondérée, puis numéro de candidature (la date de naissance
  n'est pas connue de ce service).
- Taille minimale de la photo : 200 x 250 px.

## 5. Sans Kafka, en attendant

- `scripts/test/charger-candidatures-connues.sh` remplit `candidature_connue` à partir de `candidature_db`.
- `EvenementsDeliberation` journalise seulement : `deliberation.cloturee` n'est pas publié.

## 6. Reste à faire

- Kafka : écoute de `candidature.soumise` et publication de `deliberation.cloturee`.
- OpenCV (voir section 2).
- Dockerfile de deliberation-service.
- Test de la lecture réussie des résultats définitifs (compte de rôle `service` absent du realm).
