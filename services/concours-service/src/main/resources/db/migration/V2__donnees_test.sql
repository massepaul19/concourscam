INSERT INTO etablissement (nom, sigle, type, region, ville) VALUES
 ('Faculté de Médecine et des Sciences Biomédicales (UY1)', 'FMSB',  'AUTRE',        'CENTRE',   'Yaoundé'),
 ('École Nationale Supérieure Polytechnique de Yaoundé',    'ENSPY', 'GRANDE_ECOLE', 'CENTRE',   'Yaoundé'),
 ('École Normale Supérieure de Yaoundé',                    'ENS',   'GRANDE_ECOLE', 'CENTRE',   'Yaoundé'),
 ('École Nationale d''Administration et de Magistrature',   'ENAM',  'GRANDE_ECOLE', 'CENTRE',   'Yaoundé'),
 ('Institut des Relations Internationales du Cameroun',     'IRIC',  'INSTITUT',     'CENTRE',   'Yaoundé'),
 ('Faculté de Médecine et des Sciences Pharmaceutiques (Université de Douala)', 'FMSP', 'AUTRE', 'LITTORAL', 'Douala'),
 ('École Normale Supérieure d''Enseignement Technique de Douala', 'ENSET', 'GRANDE_ECOLE', 'LITTORAL', 'Douala'),
 ('Faculté d''Agronomie et des Sciences Agricoles (Université de Dschang)', 'FASA', 'AUTRE', 'OUEST', 'Dschang');

INSERT INTO filiere (etablissement_id, code, intitule)
SELECT e.id, f.code, f.intitule FROM (VALUES
 ('FMSB',  'MG',    'Médecine générale'),
 ('FMSB',  'PHARM', 'Pharmacie'),
 ('ENSPY', 'GIN',   'Génie informatique'),
 ('ENSPY', 'GCI',   'Génie civil'),
 ('ENSPY', 'GEL',   'Génie électrique'),
 ('ENS',   'SED',   'Sciences de l''éducation'),
 ('ENAM',  'ADM',   'Administration générale'),
 ('ENAM',  'MAG',   'Magistrature'),
 ('IRIC',  'RI',    'Relations internationales'),
 ('FMSP',  'MG',    'Médecine générale'),
 ('ENSET', 'GME',   'Génie mécanique'),
 ('FASA',  'AGRO',  'Sciences agronomiques')
) AS f(sigle, code, intitule) JOIN etablissement e ON e.sigle = f.sigle;

INSERT INTO concours (etablissement_id, intitule, session, frais_inscription, statut,
                      ouverture_inscriptions, cloture_inscriptions, debut_epreuves, fin_epreuves, publication_resultats)
SELECT e.id, c.intitule, c.session, c.frais, c.statut,
       c.ouv::timestamptz, c.clo::timestamptz, c.debut::date, c.fin::date, c.pub::timestamptz
FROM (VALUES
 ('FMSB',  'Concours d''entrée en médecine générale 2026',      '2026', 50000, 'CLOTURE',   '2026-07-01 08:00+01', '2026-08-15 17:00+01', '2026-09-10', '2026-09-12', '2026-10-05 10:00+01'),
 ('FMSB',  'Concours d''entrée en pharmacie 2027',              '2027', 50000, 'PUBLIE',    '2026-11-01 08:00+01', '2026-12-20 17:00+01', '2027-01-25', '2027-01-26', '2027-02-20 10:00+01'),
 ('ENSPY', 'Concours d''entrée en génie informatique 2027',     '2027', 60000, 'PUBLIE',    '2026-11-10 08:00+01', '2027-01-15 17:00+01', '2027-02-20', '2027-02-22', '2027-03-20 10:00+01'),
 ('ENSPY', 'Concours d''entrée en génie civil 2027',            '2027', 60000, 'PUBLIE',    '2026-11-10 08:00+01', '2027-01-15 17:00+01', '2027-02-20', '2027-02-22', '2027-03-20 10:00+01'),
 ('ENS',   'Concours d''entrée à l''ENS 2026',                  '2026', 30000, 'CLOTURE',   '2026-06-01 08:00+01', '2026-07-31 17:00+01', '2026-08-30', '2026-08-31', '2026-09-25 10:00+01'),
 ('ENAM',  'Concours d''entrée à l''ENAM 2027 (Cycle A)',       '2027', 25000, 'BROUILLON', '2026-12-01 08:00+01', '2027-02-28 17:00+01', '2027-04-10', '2027-04-12', '2027-05-15 10:00+01'),
 ('ENAM',  'Concours d''entrée à l''ENAM 2027 (Magistrature)',  '2027', 25000, 'BROUILLON', '2026-12-01 08:00+01', '2027-02-28 17:00+01', '2027-04-10', '2027-04-12', '2027-05-15 10:00+01'),
 ('IRIC',  'Concours d''entrée à l''IRIC 2026',                 '2026', 40000, 'CLOTURE',   '2026-08-01 08:00+01', '2026-09-30 17:00+01', '2026-10-25', '2026-10-26', '2026-11-20 10:00+01'),
 ('FMSP',  'Concours d''entrée en médecine (Douala) 2027',      '2027', 50000, 'PUBLIE',    '2026-11-15 08:00+01', '2027-01-10 17:00+01', '2027-02-05', '2027-02-06', '2027-03-05 10:00+01'),
 ('ENSET', 'Concours d''entrée à l''ENSET 2027',                '2027', 30000, 'BROUILLON', '2026-12-05 08:00+01', '2027-02-05 17:00+01', '2027-03-15', '2027-03-16', '2027-04-10 10:00+01'),
 ('FASA',  'Concours d''entrée à la FASA 2026',                 '2026', 20000, 'CLOTURE',   '2026-07-10 08:00+01', '2026-08-31 17:00+01', '2026-09-20', '2026-09-21', '2026-10-15 10:00+01')
) AS c(sigle, intitule, session, frais, statut, ouv, clo, debut, fin, pub)
JOIN etablissement e ON e.sigle = c.sigle;

INSERT INTO filiere_offerte (concours_id, filiere_id, nombre_places)
SELECT c.id, f.id, o.places FROM (VALUES
 ('Concours d''entrée en médecine générale 2026',     'MG',    200),
 ('Concours d''entrée en pharmacie 2027',             'PHARM', 100),
 ('Concours d''entrée en génie informatique 2027',    'GIN',    60),
 ('Concours d''entrée en génie civil 2027',           'GCI',    60),
 ('Concours d''entrée à l''ENS 2026',                 'SED',   120),
 ('Concours d''entrée à l''ENAM 2027 (Cycle A)',      'ADM',   150),
 ('Concours d''entrée à l''ENAM 2027 (Magistrature)', 'MAG',    60),
 ('Concours d''entrée à l''IRIC 2026',                'RI',     80),
 ('Concours d''entrée en médecine (Douala) 2027',     'MG',    150),
 ('Concours d''entrée à l''ENSET 2027',               'GME',    70),
 ('Concours d''entrée à la FASA 2026',                'AGRO',  100)
) AS o(intitule, code, places)
JOIN concours c ON c.intitule = o.intitule
JOIN filiere f ON f.etablissement_id = c.etablissement_id AND f.code = o.code;

INSERT INTO regle_eligibilite (concours_id, type, age_min, age_max, date_reference_age, diplomes_acceptes, series_acceptees)
SELECT c.id, r.type, r.amin, r.amax, r.dref::date, r.dipl, r.series FROM (VALUES
 ('Concours d''entrée en génie informatique 2027', 'AGE',       17,   25,   '2027-12-31', NULL::text[], NULL::text[]),
 ('Concours d''entrée en génie civil 2027',        'AGE',       17,   25,   '2027-12-31', NULL,         NULL),
 ('Concours d''entrée en génie informatique 2027', 'SERIE_BAC', NULL, NULL, NULL,         NULL,         ARRAY['C','D','E','TI']),
 ('Concours d''entrée en génie civil 2027',        'SERIE_BAC', NULL, NULL, NULL,         NULL,         ARRAY['C','D','E','TI']),
 ('Concours d''entrée en pharmacie 2027',          'DIPLOME',   NULL, NULL, NULL,         ARRAY['BACCALAUREAT','GCE_ADVANCED_LEVEL'], NULL),
 ('Concours d''entrée à l''ENAM 2027 (Cycle A)',   'DIPLOME',   NULL, NULL, NULL,         ARRAY['LICENCE','MASTER'],                  NULL)
) AS r(intitule, type, amin, amax, dref, dipl, series)
JOIN concours c ON c.intitule = r.intitule;
