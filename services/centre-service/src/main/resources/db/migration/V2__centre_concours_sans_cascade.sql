ALTER TABLE centre_concours DROP CONSTRAINT centre_concours_centre_id_fkey;
ALTER TABLE centre_concours ADD CONSTRAINT centre_concours_centre_id_fkey
    FOREIGN KEY (centre_id) REFERENCES centre(id);
CREATE INDEX idx_centre_concours_centre ON centre_concours(centre_id);
