#!/usr/bin/env bash
# Données de test : N candidats camerounais, un dossier chacun, statuts variés (défaut 300).
#   ./scripts/test/charger-donnees.sh [N]       ajoute N candidats (numéros CC-SEED-xxxxxx, emails @seed.test)
#   ./scripts/test/charger-donnees.sh effacer   supprime toutes ces données de test
# Les dossiers VALIDEE sont publiés sur Kafka (dossier.valide) : centre-service et deliberation-service
# les reçoivent par leur chemin normal (services lancés avec KAFKA_ACTIF=true).
# Concours, filières et centres sont repris des dossiers déjà présents (lance pieces.sh si la base est vide).
set -euo pipefail
cd "$(dirname "$0")/../.."
P="docker exec -i pg-concours psql -U concours -v ON_ERROR_STOP=1 -q"
PT="docker exec pg-concours psql -U concours -tA"
N="${1:-300}"

if [ "$N" = effacer ]; then
  $P -d candidature_db -c "DELETE FROM candidature WHERE numero LIKE 'CC-SEED-%'"
  $P -d candidature_db -c "DELETE FROM candidat WHERE email LIKE '%@seed.test'"
  $P -d centre_db -c "DELETE FROM candidat_valide WHERE numero LIKE 'CC-SEED-%'"
  $P -d deliberation_db -c "DELETE FROM candidature_connue WHERE numero_candidature LIKE 'CC-SEED-%'"
  echo "Données de test effacées."
  exit 0
fi
[[ "$N" =~ ^[0-9]+$ ]] || { echo "usage : $0 [N | effacer]" >&2; exit 1; }

MODELES="$($PT -d candidature_db -c "SELECT count(*) FROM (SELECT DISTINCT concours_id, filiere_id, centre_id FROM candidature WHERE centre_id IS NOT NULL AND numero NOT LIKE 'CC-SEED-%') x")"
[ "$MODELES" -gt 0 ] || { echo "Aucun dossier de référence : lance d'abord ./scripts/test/pieces.sh" >&2; exit 1; }
DEBUT="$($PT -d candidature_db -c "SELECT COALESCE(max(substring(numero from 9)::int), 0) FROM candidature WHERE numero LIKE 'CC-SEED-%'")"
echo "Chargement de $N candidats ($MODELES combinaisons concours/filière/centre)..."

$P -d candidature_db -v debut="$DEBUT" -v n="$N" <<'SQL'
BEGIN;
CREATE TEMP TABLE modele AS
  SELECT row_number() OVER () - 1 AS i, m.* FROM (
    SELECT DISTINCT concours_id, concours_intitule, concours_session, etablissement_id, etablissement_nom,
           etablissement_sigle, frais_inscription, filiere_id, filiere_code, filiere_intitule, centre_id
    FROM candidature WHERE centre_id IS NOT NULL AND numero NOT LIKE 'CC-SEED-%') m;

CREATE TEMP TABLE gen AS
WITH l AS (SELECT
  ARRAY['Mballa','Nkomo','Fotso','Tchoumi','Ndongo','Essomba','Kamga','Biyong','Ngono','Atangana','Mbarga','Tagne',
        'Nana','Kouam','Onana','Ekani','Owona','Ayissi','Manga','Etoundi','Tchinda','Djoumessi','Ngassa','Wamba',
        'Abena','Bekolo','Evina','Mvondo','Zambo','Fouda','Simo','Tamo','Nguemo','Talla','Kenfack','Njoya',
        'Mouliom','Hamadou','Abdoulaye','Ndzana'] AS noms,
  ARRAY['Aïcha','Marie-Claire','Estelle','Brenda','Carine','Ornella','Sandrine','Nadège','Flore','Grâce','Laure',
        'Mireille','Prisca','Raïssa','Sylvie','Vanessa','Christelle','Armelle'] AS pf,
  ARRAY['Jean-Paul','Cédric','Éric','Hervé','Landry','Serge','Franck','Boris','Yannick','Steve','Brice','Arnaud',
        'Patrick','Rodrigue','Junior','Aristide','Gaël','Fabrice'] AS pm,
  ARRAY['Yaoundé','Douala','Bafoussam','Garoua','Bamenda','Bertoua','Ebolowa','Maroua','Ngaoundéré','Kribi',
        'Limbe','Buea','Dschang','Edéa'] AS lieux)
SELECT s.n, s.cid, s.sexe,
  s.noms[1 + floor(random() * array_length(s.noms, 1))::int] AS nom,
  CASE WHEN s.sexe = 'FEMININ' THEN s.pf[1 + floor(random() * array_length(s.pf, 1))::int]
       ELSE s.pm[1 + floor(random() * array_length(s.pm, 1))::int] END AS prenoms,
  s.lieux[1 + floor(random() * array_length(s.lieux, 1))::int] AS lieu,
  CASE WHEN random() < 0.7 THEN 'BACCALAUREAT' ELSE 'GCE_ADVANCED_LEVEL' END AS diplome,
  CASE WHEN s.rs < 0.05 THEN 'BROUILLON' WHEN s.rs < 0.25 THEN 'SOUMISE' WHEN s.rs < 0.40 THEN 'PAYEE'
       WHEN s.rs < 0.85 THEN 'VALIDEE' ELSE 'REJETEE' END AS statut,
  now() - s.rd * interval '30 days' AS t0
FROM (SELECT g AS n, gen_random_uuid() AS cid,
             CASE WHEN random() < 0.5 THEN 'FEMININ' ELSE 'MASCULIN' END AS sexe,
             random() AS rs, random() AS rd, l.*
      FROM generate_series(:debut + 1, :debut + :n) g, l) s;

INSERT INTO candidat (id, email, nom, prenoms, date_naissance, lieu_naissance, sexe, nationalite, telephone,
                      diplome, serie, annee_obtention_diplome)
SELECT cid, 'candidat' || n || '@seed.test', nom, prenoms, date '1999-01-01' + floor(random() * 3650)::int,
       lieu, sexe, 'Camerounaise', '+2376' || lpad(floor(random() * 100000000)::bigint::text, 8, '0'), diplome,
       CASE WHEN diplome = 'BACCALAUREAT' THEN (ARRAY['C','D','E','A4','F3','G2'])[1 + floor(random() * 6)::int] END,
       2022 + floor(random() * 5)::int
FROM gen;

INSERT INTO candidature (numero, candidat_id, concours_id, concours_intitule, concours_session, etablissement_id,
                         etablissement_nom, etablissement_sigle, frais_inscription, filiere_id, filiere_code,
                         filiere_intitule, statut, date_creation, date_soumission, centre_id, motif_rejet, date_decision)
SELECT 'CC-SEED-' || lpad(g.n::text, 6, '0'), g.cid, m.concours_id, m.concours_intitule, m.concours_session,
       m.etablissement_id, m.etablissement_nom, m.etablissement_sigle, m.frais_inscription, m.filiere_id,
       m.filiere_code, m.filiere_intitule, g.statut, g.t0,
       CASE WHEN g.statut <> 'BROUILLON' THEN least(now(), g.t0 + interval '2 hours') END,
       m.centre_id,
       CASE WHEN g.statut = 'REJETEE' THEN
         (ARRAY['Acte de naissance illisible.','Diplôme non conforme au concours.','Photo d''identité inutilisable.'])
         [1 + floor(random() * 3)::int] END,
       CASE WHEN g.statut IN ('VALIDEE', 'REJETEE') THEN least(now(), g.t0 + interval '2 days') END
FROM gen g JOIN modele m ON m.i = g.n % (SELECT count(*) FROM modele);
COMMIT;
SELECT statut, count(*) FROM candidature WHERE numero LIKE 'CC-SEED-%' GROUP BY 1 ORDER BY 2 DESC;
SQL

# Les dossiers validés suivent le chemin normal : événement Kafka, puis centre-service et délibération.
$PT -d candidature_db -c "SELECT json_build_object('eventId', gen_random_uuid(), 'type', 'dossier.valide', 'version', 1,
    'occurredAt', now(), 'data', json_build_object('candidatureId', id, 'numero', numero, 'candidatId', candidat_id,
    'concoursId', concours_id, 'centreId', centre_id, 'filiereId', filiere_id))::text
  FROM candidature WHERE numero LIKE 'CC-SEED-%' AND statut = 'VALIDEE' AND substring(numero from 9)::int > $DEBUT" \
  | docker compose exec -T kafka /opt/kafka/bin/kafka-console-producer.sh --bootstrap-server localhost:9092 --topic dossier.valide
sleep 10
echo "Reçus par centre-service : $($PT -d centre_db -c "SELECT count(*) FROM candidat_valide WHERE numero LIKE 'CC-SEED-%'")"
echo "Reçus par la délibération : $($PT -d deliberation_db -c "SELECT count(*) FROM candidature_connue WHERE numero_candidature LIKE 'CC-SEED-%'")"
