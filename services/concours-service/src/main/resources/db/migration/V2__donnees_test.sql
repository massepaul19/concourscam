INSERT INTO etablissement (code, nom, ville, type) VALUES
 ('FMSB',  'Faculté de Médecine et des Sciences Biomédicales (UY1)', 'Yaoundé', 'FACULTE'),
 ('ENSPY', 'École Nationale Supérieure Polytechnique de Yaoundé',    'Yaoundé', 'GRANDE_ECOLE'),
 ('ENS',   'École Normale Supérieure de Yaoundé',                    'Yaoundé', 'GRANDE_ECOLE'),
 ('ENAM',  'École Nationale d''Administration et de Magistrature',   'Yaoundé', 'GRANDE_ECOLE'),
 ('IRIC',  'Institut des Relations Internationales du Cameroun',     'Yaoundé', 'INSTITUT'),
 ('FMSP',  'Faculté de Médecine et des Sciences Pharmaceutiques (Université de Douala)', 'Douala', 'FACULTE'),
 ('ENSET', 'École Normale Supérieure d''Enseignement Technique de Douala', 'Douala', 'GRANDE_ECOLE'),
 ('FASA',  'Faculté d''Agronomie et des Sciences Agricoles (Université de Dschang)', 'Dschang', 'FACULTE');

INSERT INTO filiere (etablissement_id, nom, niveau, places)
SELECT e.id, f.nom, f.niveau, f.places FROM (VALUES
 ('FMSB',  'Médecine générale',                'Cycle 1',  200),
 ('FMSB',  'Pharmacie',                        'Cycle 1',  100),
 ('ENSPY', 'Génie informatique',               'Cycle ingénieur', 60),
 ('ENSPY', 'Génie civil',                      'Cycle ingénieur', 60),
 ('ENSPY', 'Génie électrique',                 'Cycle ingénieur', 50),
 ('ENS',   'Sciences de l''éducation',         'Licence',  120),
 ('ENAM',  'Administration générale',          'Cycle A',  150),
 ('ENAM',  'Magistrature',                     'Cycle A',   60),
 ('IRIC',  'Relations internationales',        'Master',    80),
 ('FMSP',  'Médecine générale',                'Cycle 1',  150),
 ('ENSET', 'Génie mécanique',                  'Licence',   70),
 ('FASA',  'Sciences agronomiques',            'Licence',  100)
) AS f(code, nom, niveau, places)
JOIN etablissement e ON e.code = f.code;

INSERT INTO concours (etablissement_id, filiere_id, nom, annee, date_ouverture, date_cloture, date_epreuve, frais_inscription, statut)
SELECT e.id, fi.id, c.nom, c.annee, c.d_ouv::date, c.d_clo::date, c.d_epr::date, c.frais, c.statut
FROM (VALUES
 ('FMSB',  'Médecine générale',  'Concours d''entrée en médecine 2026',            2026, '2026-07-01', '2026-08-15', '2026-09-10', 50000, 'TERMINE'),
 ('FMSB',  'Pharmacie',          'Concours d''entrée en pharmacie 2027',           2027, '2026-11-01', '2026-12-20', '2027-01-25', 50000, 'OUVERT'),
 ('ENSPY', 'Génie informatique', 'Concours d''entrée en génie informatique 2027',  2027, '2026-11-10', '2027-01-15', '2027-02-20', 60000, 'OUVERT'),
 ('ENSPY', 'Génie civil',        'Concours d''entrée en génie civil 2027',         2027, '2026-11-10', '2027-01-15', '2027-02-20', 60000, 'OUVERT'),
 ('ENS',   'Sciences de l''éducation', 'Concours d''entrée à l''ENS 2026',         2026, '2026-06-01', '2026-07-31', '2026-08-30', 30000, 'CLOS'),
 ('ENAM',  'Administration générale', 'Concours d''entrée à l''ENAM 2027 (Cycle A)', 2027, '2026-12-01', '2027-02-28', '2027-04-10', 25000, 'BROUILLON'),
 ('ENAM',  'Magistrature',       'Concours d''entrée à l''ENAM 2027 (Magistrature)', 2027, '2026-12-01', '2027-02-28', '2027-04-10', 25000, 'BROUILLON'),
 ('IRIC',  'Relations internationales', 'Concours d''entrée à l''IRIC 2026',       2026, '2026-08-01', '2026-09-30', '2026-10-25', 40000, 'CLOS'),
 ('FMSP',  'Médecine générale',  'Concours d''entrée en médecine (Douala) 2027',   2027, '2026-11-15', '2027-01-10', '2027-02-05', 50000, 'OUVERT'),
 ('ENSET', 'Génie mécanique',    'Concours d''entrée à l''ENSET 2027',             2027, '2026-12-05', '2027-02-05', '2027-03-15', 30000, 'BROUILLON'),
 ('FASA',  'Sciences agronomiques', 'Concours d''entrée à la FASA 2026',           2026, '2026-07-10', '2026-08-31', '2026-09-20', 20000, 'TERMINE')
) AS c(code, filiere, nom, annee, d_ouv, d_clo, d_epr, frais, statut)
JOIN etablissement e ON e.code = c.code
JOIN filiere fi ON fi.etablissement_id = e.id AND fi.nom = c.filiere;
