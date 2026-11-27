# Huit services métier

## Statut
Acceptée (27 novembre 2026).

## Contexte
Le sujet (Projet 7) liste huit services. Notre première architecture en comptait six :
les centres étaient dans concours-service, les documents dans candidature-service.

## Décision
Créer centre-service (centres, salles, répartition, présences ; PostgreSQL, port 8087)
et document-service (pièces, photos, convocations PDF ; MinIO, port 8088).
centre-service publie candidat.affecte.

## Conséquences
- Deux conteneurs de plus (17 au lieu de 15).
- Les pièces, déjà codées dans candidature-service, seront déplacées (tâche #76).
  Les URL restent les mêmes pour le front.
- Le découpage suit le sujet, une itération par service.
