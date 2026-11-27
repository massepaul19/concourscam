#!/bin/bash
# Exécuté une seule fois, au premier démarrage de PostgreSQL.
# Crée une base et un utilisateur par service.
set -e

create_db() {
  local db="$1" user="$2" pass="$3"
  psql -v ON_ERROR_STOP=1 --username "$POSTGRES_USER" --dbname postgres <<SQL
CREATE USER $user WITH PASSWORD '$pass';
CREATE DATABASE $db OWNER $user;
SQL
}

create_db concours_db      concours_user      "$CONCOURS_DB_PASSWORD"
create_db candidature_db   candidature_user   "$CANDIDATURE_DB_PASSWORD"
create_db paiement_db      paiement_user      "$PAIEMENT_DB_PASSWORD"
create_db deliberation_db  deliberation_user  "$DELIBERATION_DB_PASSWORD"
create_db resultat_db      resultat_user      "$RESULTAT_DB_PASSWORD"
create_db centre_db        centre_user        "$CENTRE_DB_PASSWORD"
create_db document_db      document_user      "$DOCUMENT_DB_PASSWORD"
create_db keycloak_db      keycloak_user      "$KEYCLOAK_DB_PASSWORD"
