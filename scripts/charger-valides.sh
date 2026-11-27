#!/usr/bin/env bash
# Provisoire (sans Kafka) : copie les dossiers VALIDEE de candidature_db vers centre_db.
# Rejouable : les dossiers déjà copiés sont ignorés.
docker exec pg-concours psql -U concours -d candidature_db -tA -c \
  "SELECT format('INSERT INTO candidat_valide VALUES (%L,%L,%L,%L,%L) ON CONFLICT DO NOTHING;', id, concours_id, candidat_id, numero, centre_id) FROM candidature WHERE statut='VALIDEE' AND centre_id IS NOT NULL" \
  | docker exec -i pg-concours psql -U concours -d centre_db
docker exec pg-concours psql -U concours -d centre_db -c "SELECT count(*) AS valides_charges FROM candidat_valide;"
