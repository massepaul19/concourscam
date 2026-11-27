CREATE TABLE resultat (
    concours_id         UUID          NOT NULL,
    numero              VARCHAR(40)   NOT NULL,
    filiere_id          UUID          NOT NULL,
    rang                INT           NOT NULL CHECK (rang >= 1),
    moyenne             NUMERIC(5,2)  NOT NULL,
    decision            VARCHAR(20)   NOT NULL CHECK (decision IN ('ADMIS','LISTE_ATTENTE','REFUSE')),
    rang_liste_attente  INT,
    PRIMARY KEY (concours_id, numero)
);
CREATE INDEX idx_resultat_filiere ON resultat(concours_id, filiere_id, rang);

CREATE TABLE publication (
    concours_id       UUID PRIMARY KEY,
    statut            VARCHAR(20) NOT NULL CHECK (statut IN ('PRET','PUBLIE')),
    nombre_resultats  INT         NOT NULL,
    publie_le         TIMESTAMPTZ
);
