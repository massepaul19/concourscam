#!/usr/bin/env bash
# Provisoire (sans Kafka) : remplit candidature_connue (deliberation_db) avec les dossiers soumis de candidature_db.
# Rejouable.
docker exec pg-concours psql -U concours -d candidature_db -tA -c \
  "SELECT format('INSERT INTO candidature_connue VALUES (%L,%L,%L) ON CONFLICT DO NOTHING;', numero, concours_id, filiere_id) FROM candidature WHERE statut <> 'BROUILLON'" \
  | docker exec -i pg-concours psql -U concours -d deliberation_db
docker exec pg-concours psql -U concours -d deliberation_db -c "SELECT count(*) AS candidatures_connues FROM candidature_connue;"
