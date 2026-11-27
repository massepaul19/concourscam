#!/usr/bin/env bash
# Provisoire (sans Kafka) : crée une affectation factice dans document_db pour chaque dossier de candidature_db.
# Rejouable : les affectations déjà créées sont ignorées.
docker exec pg-concours psql -U concours -d candidature_db -tA -c \
  "SELECT format('INSERT INTO affectation VALUES (%L,%L,%L,%L,%L,%L,%s,now() + interval ''30 days'') ON CONFLICT DO NOTHING;', id, numero, candidat_id, concours_id, 'Centre de test', 'Salle A', row_number() OVER (ORDER BY numero)) FROM candidature" \
  | docker exec -i pg-concours psql -U concours -d document_db
docker exec pg-concours psql -U concours -d document_db -c "SELECT count(*) AS affectations FROM affectation;"
