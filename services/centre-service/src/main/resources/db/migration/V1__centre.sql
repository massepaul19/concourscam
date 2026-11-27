CREATE TABLE centre (
    id         UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    nom        VARCHAR(150) NOT NULL,
    ville      VARCHAR(100) NOT NULL,
    adresse    VARCHAR(255),
    actif      BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE TABLE salle (
    id        UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    centre_id UUID NOT NULL REFERENCES centre(id) ON DELETE CASCADE,
    nom       VARCHAR(100) NOT NULL,
    capacite  INTEGER NOT NULL CHECK (capacite > 0),
    UNIQUE (centre_id, nom)
);

CREATE TABLE centre_concours (
    concours_id UUID NOT NULL,
    centre_id   UUID NOT NULL REFERENCES centre(id) ON DELETE CASCADE,
    PRIMARY KEY (concours_id, centre_id)
);

CREATE TABLE affectation (
    id          UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    concours_id UUID NOT NULL,
    candidat_id UUID NOT NULL,
    salle_id    UUID NOT NULL REFERENCES salle(id),
    place       INTEGER NOT NULL CHECK (place > 0),
    UNIQUE (concours_id, candidat_id),
    UNIQUE (concours_id, salle_id, place)
);

CREATE TABLE presence (
    id             UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    affectation_id UUID NOT NULL UNIQUE REFERENCES affectation(id) ON DELETE CASCADE,
    present        BOOLEAN NOT NULL,
    pointe_le      TIMESTAMPTZ NOT NULL DEFAULT now(),
    pointe_par     VARCHAR(100)
);
