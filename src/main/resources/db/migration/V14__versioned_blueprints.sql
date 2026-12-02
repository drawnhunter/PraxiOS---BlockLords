ALTER TABLE buildings ADD COLUMN blueprint_version TEXT NOT NULL DEFAULT 'legacy-v1';
ALTER TABLE build_sites ADD COLUMN blueprint_version TEXT NOT NULL DEFAULT 'legacy-v1';
