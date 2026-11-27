-- Les infos de la candidature sont copiées à l'ajout : candidature-service reste propriétaire.
CREATE TABLE piece (
    id               UUID PRIMARY KEY,
    candidature_id   UUID         NOT NULL,
    candidat_id      UUID         NOT NULL,
    concours_id      UUID         NOT NULL,
    etablissement_id UUID         NOT NULL,
    numero           VARCHAR(40)  NOT NULL,
    type             VARCHAR(20)  NOT NULL CHECK (type IN ('ACTE_NAISSANCE','DIPLOME','PHOTO_IDENTITE','CNI',
                     'RELEVE_NOTES','AUTRE')),
    nom_fichier      VARCHAR(255) NOT NULL,
    type_mime        VARCHAR(50)  NOT NULL,
    taille           BIGINT       NOT NULL CHECK (taille >= 0),
    normalisee       BOOLEAN      NOT NULL DEFAULT false,
    empreinte        CHAR(64)     NOT NULL,
    date_ajout       TIMESTAMPTZ  NOT NULL DEFAULT now()
);
CREATE UNIQUE INDEX uq_piece_type ON piece(candidature_id, type) WHERE type <> 'AUTRE';
CREATE INDEX idx_piece_candidature ON piece(candidature_id);
CREATE INDEX idx_piece_empreinte   ON piece(empreinte, type);

-- Alimentée par candidat.affecte (convocation).
CREATE TABLE affectation (
    candidature_id UUID PRIMARY KEY,
    numero         VARCHAR(40)  NOT NULL,
    candidat_id    UUID         NOT NULL,
    concours_id    UUID         NOT NULL,
    centre         VARCHAR(200) NOT NULL,
    salle          VARCHAR(100) NOT NULL,
    numero_place   INT          NOT NULL,
    date_epreuve   TIMESTAMPTZ  NOT NULL
);
