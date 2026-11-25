-- Structure alignée sur contracts/openapi/concours-service.yaml
CREATE TABLE etablissement (
    id            UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    nom           VARCHAR(200) NOT NULL CHECK (char_length(nom) >= 2),
    sigle         VARCHAR(20),
    type          VARCHAR(20)  NOT NULL CHECK (type IN ('GRANDE_ECOLE','INSTITUT','BTS','AUTRE')),
    region        VARCHAR(20)  NOT NULL CHECK (region IN ('ADAMAOUA','CENTRE','EST','EXTREME_NORD',
                  'LITTORAL','NORD','NORD_OUEST','OUEST','SUD','SUD_OUEST')),
    ville         VARCHAR(100) NOT NULL,
    adresse       VARCHAR(300),
    email         VARCHAR(200),
    telephone     VARCHAR(20)  CHECK (telephone ~ '^\+237[26][0-9]{8}$'),
    site_web      VARCHAR(300),
    date_creation TIMESTAMPTZ  NOT NULL DEFAULT now()
);

CREATE TABLE filiere (
    id               UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    etablissement_id UUID         NOT NULL REFERENCES etablissement(id),
    code             VARCHAR(20)  NOT NULL CHECK (code ~ '^[A-Z0-9_-]{2,20}$'),
    intitule         VARCHAR(200) NOT NULL CHECK (char_length(intitule) >= 2),
    description      VARCHAR(2000),
    UNIQUE (etablissement_id, code)
);

CREATE TABLE concours (
    id                      UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    etablissement_id        UUID         NOT NULL REFERENCES etablissement(id),
    intitule                VARCHAR(250) NOT NULL CHECK (char_length(intitule) >= 3),
    description             VARCHAR(5000),
    session                 VARCHAR(20)  NOT NULL,
    frais_inscription       INT          NOT NULL CHECK (frais_inscription >= 0),   -- FCFA
    statut                  VARCHAR(20)  NOT NULL DEFAULT 'BROUILLON'
                            CHECK (statut IN ('BROUILLON','PUBLIE','CLOTURE')),
    -- calendrier
    ouverture_inscriptions  TIMESTAMPTZ  NOT NULL,
    cloture_inscriptions    TIMESTAMPTZ  NOT NULL,
    debut_epreuves          DATE         NOT NULL,
    fin_epreuves            DATE         NOT NULL,
    publication_resultats   TIMESTAMPTZ,
    date_creation           TIMESTAMPTZ  NOT NULL DEFAULT now(),
    date_modification       TIMESTAMPTZ  NOT NULL DEFAULT now(),
    CHECK (ouverture_inscriptions < cloture_inscriptions),
    CHECK (debut_epreuves <= fin_epreuves)
);

CREATE TABLE regle_eligibilite (
    id                 UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    concours_id        UUID        NOT NULL REFERENCES concours(id) ON DELETE CASCADE,
    type               VARCHAR(20) NOT NULL CHECK (type IN ('AGE','DIPLOME','SERIE_BAC')),
    age_min            INT CHECK (age_min BETWEEN 0 AND 100),
    age_max            INT CHECK (age_max BETWEEN 0 AND 100),
    date_reference_age DATE,
    diplomes_acceptes  TEXT[],
    series_acceptees   TEXT[],
    CHECK (diplomes_acceptes IS NULL OR diplomes_acceptes <@ ARRAY['BEPC','PROBATOIRE','BACCALAUREAT',
           'GCE_ADVANCED_LEVEL','BTS','DUT','LICENCE','MASTER']),
    CHECK (type <> 'AGE' OR (date_reference_age IS NOT NULL AND (age_min IS NOT NULL OR age_max IS NOT NULL))),
    CHECK (type <> 'DIPLOME' OR cardinality(diplomes_acceptes) >= 1),
    CHECK (type <> 'SERIE_BAC' OR cardinality(series_acceptees) >= 1)
);

CREATE TABLE filiere_offerte (
    concours_id   UUID NOT NULL REFERENCES concours(id) ON DELETE CASCADE,
    filiere_id    UUID NOT NULL REFERENCES filiere(id),
    nombre_places INT  NOT NULL CHECK (nombre_places >= 1),
    PRIMARY KEY (concours_id, filiere_id)
);

CREATE INDEX idx_filiere_etab      ON filiere(etablissement_id);
CREATE INDEX idx_concours_etab     ON concours(etablissement_id);
CREATE INDEX idx_concours_statut   ON concours(statut);
CREATE INDEX idx_regle_concours    ON regle_eligibilite(concours_id);
