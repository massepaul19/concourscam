-- Structure alignée sur contracts/openapi/candidature-service.yaml
CREATE SEQUENCE seq_candidature START WITH 1;

CREATE TABLE candidat (
    id                      UUID PRIMARY KEY,            -- identifiant du compte Keycloak (sub)
    email                   VARCHAR(200),
    nom                     VARCHAR(100) NOT NULL,
    prenoms                 VARCHAR(150) NOT NULL,
    date_naissance          DATE         NOT NULL,
    lieu_naissance          VARCHAR(100),
    sexe                    VARCHAR(10)  NOT NULL CHECK (sexe IN ('MASCULIN','FEMININ')),
    nationalite             VARCHAR(60),
    telephone               VARCHAR(20)  NOT NULL CHECK (telephone ~ '^\+237[26][0-9]{8}$'),
    diplome                 VARCHAR(20)  NOT NULL CHECK (diplome IN ('BEPC','PROBATOIRE','BACCALAUREAT',
                            'GCE_ADVANCED_LEVEL','BTS','DUT','LICENCE','MASTER')),
    serie                   VARCHAR(10),
    annee_obtention_diplome INT CHECK (annee_obtention_diplome BETWEEN 1980 AND 2100),
    date_creation           TIMESTAMPTZ  NOT NULL DEFAULT now(),
    date_modification       TIMESTAMPTZ  NOT NULL DEFAULT now()
);

-- Les infos du concours sont copiées à la création : concours-service reste propriétaire des données.
CREATE TABLE candidature (
    id                  UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    numero              VARCHAR(40)  NOT NULL UNIQUE,
    candidat_id         UUID         NOT NULL REFERENCES candidat(id),
    concours_id         UUID         NOT NULL,
    concours_intitule   VARCHAR(250) NOT NULL,
    concours_session    VARCHAR(20)  NOT NULL,
    etablissement_id    UUID         NOT NULL,
    etablissement_nom   VARCHAR(200) NOT NULL,
    etablissement_sigle VARCHAR(20),
    frais_inscription   INT          NOT NULL DEFAULT 0,
    filiere_id          UUID         NOT NULL,
    filiere_code        VARCHAR(20),
    filiere_intitule    VARCHAR(200),
    statut              VARCHAR(20)  NOT NULL DEFAULT 'BROUILLON' CHECK (statut IN ('BROUILLON','SOUMISE')),
    date_creation       TIMESTAMPTZ  NOT NULL DEFAULT now(),
    date_soumission     TIMESTAMPTZ,
    UNIQUE (candidat_id, concours_id)
);

CREATE TABLE piece (
    id             UUID PRIMARY KEY,
    candidature_id UUID         NOT NULL REFERENCES candidature(id) ON DELETE CASCADE,
    type           VARCHAR(20)  NOT NULL CHECK (type IN ('ACTE_NAISSANCE','DIPLOME','PHOTO_IDENTITE','CNI',
                   'RELEVE_NOTES','AUTRE')),
    nom_fichier    VARCHAR(255) NOT NULL,
    type_mime      VARCHAR(50)  NOT NULL,
    taille         BIGINT       NOT NULL CHECK (taille >= 0),
    date_ajout     TIMESTAMPTZ  NOT NULL DEFAULT now()
);

-- Une seule pièce par type, sauf AUTRE.
CREATE UNIQUE INDEX uq_piece_type ON piece(candidature_id, type) WHERE type <> 'AUTRE';

CREATE INDEX idx_candidature_candidat  ON candidature(candidat_id);
CREATE INDEX idx_candidature_concours  ON candidature(concours_id, statut);
CREATE INDEX idx_piece_candidature     ON piece(candidature_id);
