-- Statuts de la décision de l'agent (contrat : PAYEE, VALIDEE, REJETEE), motif de rejet et date de décision.
ALTER TABLE candidature DROP CONSTRAINT candidature_statut_check;
ALTER TABLE candidature ADD CONSTRAINT candidature_statut_check
    CHECK (statut IN ('BROUILLON','SOUMISE','PAYEE','VALIDEE','REJETEE'));
ALTER TABLE candidature ADD COLUMN motif_rejet   VARCHAR(500);
ALTER TABLE candidature ADD COLUMN date_decision TIMESTAMPTZ;
