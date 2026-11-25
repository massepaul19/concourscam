CREATE TABLE etablissement (
    id      BIGSERIAL PRIMARY KEY,
    code    VARCHAR(20)  NOT NULL UNIQUE,
    nom     VARCHAR(200) NOT NULL,
    ville   VARCHAR(100) NOT NULL,
    type    VARCHAR(30)  NOT NULL
);

CREATE TABLE filiere (
    id               BIGSERIAL PRIMARY KEY,
    etablissement_id BIGINT       NOT NULL REFERENCES etablissement(id),
    nom              VARCHAR(200) NOT NULL,
    niveau           VARCHAR(50)  NOT NULL,
    places           INT          NOT NULL CHECK (places > 0)
);

CREATE TABLE concours (
    id               BIGSERIAL PRIMARY KEY,
    etablissement_id BIGINT       NOT NULL REFERENCES etablissement(id),
    filiere_id       BIGINT       NOT NULL REFERENCES filiere(id),
    nom              VARCHAR(250) NOT NULL,
    annee            INT          NOT NULL,
    date_ouverture   DATE         NOT NULL,
    date_cloture     DATE         NOT NULL,
    date_epreuve     DATE         NOT NULL,
    frais_inscription INT         NOT NULL,   -- en FCFA
    statut           VARCHAR(20)  NOT NULL
        CHECK (statut IN ('BROUILLON','OUVERT','CLOS','TERMINE')),
    CHECK (date_cloture >= date_ouverture)
);

CREATE INDEX idx_filiere_etab   ON filiere(etablissement_id);
CREATE INDEX idx_concours_etab  ON concours(etablissement_id);
CREATE INDEX idx_concours_statut ON concours(statut);
