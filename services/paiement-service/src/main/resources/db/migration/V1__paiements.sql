-- paiement-service : tables de base. Ne jamais modifier ce fichier une fois appliqué : en ajouter un nouveau (V2__...).

-- Candidatures soumises, connues par l'événement candidature.soumise.
CREATE TABLE candidature_connue (
    candidature_id    uuid PRIMARY KEY,
    numero            varchar(30) NOT NULL,
    candidat_id       uuid        NOT NULL,
    concours_id       uuid        NOT NULL,
    etablissement_id  uuid        NOT NULL,
    frais_inscription bigint      NOT NULL CHECK (frais_inscription >= 0)
);

CREATE TABLE paiement (
    id                  uuid PRIMARY KEY,
    candidature_id      uuid        NOT NULL REFERENCES candidature_connue (candidature_id),
    concours_id         uuid        NOT NULL,
    numero_candidature  varchar(30) NOT NULL,
    candidat_id         uuid        NOT NULL,
    etablissement_id    uuid        NOT NULL,
    montant             bigint      NOT NULL CHECK (montant >= 0),
    operateur           varchar(20) NOT NULL,
    telephone           varchar(20) NOT NULL,
    statut              varchar(20) NOT NULL,
    motif_echec         varchar(40),
    reference_operateur varchar(80),
    date_creation       timestamptz NOT NULL,
    expire_le           timestamptz NOT NULL,
    date_confirmation   timestamptz
);

-- Un seul paiement en cours ou confirmé par candidature (filet de sécurité de la base).
CREATE UNIQUE INDEX uq_paiement_actif ON paiement (candidature_id) WHERE statut IN ('EN_ATTENTE', 'CONFIRME');
CREATE UNIQUE INDEX uq_paiement_reference ON paiement (reference_operateur) WHERE reference_operateur IS NOT NULL;
CREATE INDEX ix_paiement_candidat ON paiement (candidat_id);
CREATE INDEX ix_paiement_concours ON paiement (concours_id);

-- Événements Kafka déjà traités (un message peut arriver deux fois).
CREATE TABLE evenement_traite (
    event_id  uuid PRIMARY KEY,
    traite_le timestamptz NOT NULL
);
