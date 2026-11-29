CREATE TABLE village_chunks (
    id INTEGER PRIMARY KEY AUTOINCREMENT,
    village_id INTEGER NOT NULL REFERENCES villages(id) ON DELETE CASCADE,
    world_uuid TEXT NOT NULL,
    chunk_x INTEGER NOT NULL,
    chunk_z INTEGER NOT NULL,
    claimed_at INTEGER NOT NULL,
    claim_reason TEXT NOT NULL CHECK (claim_reason IN ('FOUNDING', 'MANUAL', 'MIGRATION')),
    UNIQUE(world_uuid, chunk_x, chunk_z)
);

CREATE INDEX village_chunks_village_idx ON village_chunks(village_id);

CREATE TABLE personal_plots (
    id INTEGER PRIMARY KEY AUTOINCREMENT,
    chunk_id INTEGER NOT NULL,
    village_id INTEGER NOT NULL,
    owner_uuid TEXT NOT NULL,
    world_uuid TEXT NOT NULL,
    chunk_x INTEGER NOT NULL,
    chunk_z INTEGER NOT NULL,
    status TEXT NOT NULL CHECK (status IN ('ASSIGNED', 'FORMER', 'RELEASED')),
    created_at INTEGER NOT NULL,
    membership_ended_at INTEGER
);

CREATE UNIQUE INDEX personal_plots_chunk_active_idx
    ON personal_plots(chunk_id) WHERE status <> 'RELEASED';
CREATE UNIQUE INDEX personal_plots_owner_active_idx
    ON personal_plots(village_id, owner_uuid) WHERE status <> 'RELEASED';
CREATE INDEX personal_plots_region_idx
    ON personal_plots(world_uuid, chunk_x, chunk_z);
CREATE INDEX personal_plots_status_idx ON personal_plots(status);
