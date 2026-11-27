#!/usr/bin/env bash
# Provisoire (sans deliberation-service ni Kafka) : fabrique des résultats factices dans resultat_db
# pour chaque dossier de candidature_db (rang 1 admis, rang 2 liste d'attente, les autres refusés).
# Rejouable. Le concours passe à PRET, pas à PUBLIE : la publication se fait par l'API.
{
  docker exec pg-concours psql -U concours -d candidature_db -tA -c \
    "SELECT format('INSERT INTO resultat VALUES (%L,%L,%L,%s,%s,%L,%L) ON CONFLICT DO NOTHING;', concours_id, numero, filiere_id, rang, round(16 - rang * 1.5, 2), dec, att)
     FROM (SELECT concours_id, numero, filiere_id, rang,
                  CASE rang WHEN 1 THEN 'ADMIS' WHEN 2 THEN 'LISTE_ATTENTE' ELSE 'REFUSE' END AS dec,
                  CASE WHEN rang = 2 THEN 1 END AS att
           FROM (SELECT *, row_number() OVER (PARTITION BY concours_id, filiere_id ORDER BY numero) AS rang FROM candidature) t) u"
  docker exec pg-concours psql -U concours -d candidature_db -tA -c \
    "SELECT format('INSERT INTO publication (concours_id, statut, nombre_resultats) VALUES (%L,''PRET'',%s) ON CONFLICT DO NOTHING;', concours_id, count(*)) FROM candidature GROUP BY concours_id"
} | docker exec -i pg-concours psql -U concours -d resultat_db
docker exec pg-concours psql -U concours -d resultat_db -c "SELECT statut, count(*) FROM publication GROUP BY statut;" -c "SELECT count(*) AS resultats FROM resultat;"
