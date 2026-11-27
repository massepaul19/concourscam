-- Candidats validés à répartir (alimentés plus tard par l'écoute Kafka de dossier.valide).
CREATE TABLE candidat_valide (
    candidature_id UUID PRIMARY KEY,
    concours_id    UUID NOT NULL,
    candidat_id    UUID NOT NULL,
    numero         VARCHAR(30) NOT NULL,
    centre_id      UUID NOT NULL
);
CREATE INDEX idx_candidat_valide_concours ON candidat_valide(concours_id);

-- Ce que le contrat expose d'une affectation.
ALTER TABLE affectation ADD COLUMN candidature_id UUID UNIQUE;
ALTER TABLE affectation ADD COLUMN numero         VARCHAR(30);
ALTER TABLE affectation ADD COLUMN date_epreuve   TIMESTAMPTZ;
