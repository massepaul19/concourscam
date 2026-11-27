-- Centre d'examen choisi par le candidat (centre-service reste propriétaire des centres).
-- Nullable : les candidatures déjà en base n'ont pas de centre.
ALTER TABLE candidature ADD COLUMN centre_id UUID;
