CREATE TABLE workers_v13 (
    id INTEGER PRIMARY KEY AUTOINCREMENT,
    village_id INTEGER NOT NULL REFERENCES villages(id) ON DELETE CASCADE,
    villager_uuid TEXT NOT NULL UNIQUE,
    building_id INTEGER NOT NULL REFERENCES buildings(id) ON DELETE CASCADE,
    job TEXT NOT NULL CHECK (job IN ('FARMER', 'MINER', 'BUILDER')),
    assigned_at INTEGER NOT NULL
);

INSERT INTO workers_v13(id, village_id, villager_uuid, building_id, job, assigned_at)
SELECT id, village_id, villager_uuid, building_id, job, assigned_at FROM workers;

DROP TABLE workers;
ALTER TABLE workers_v13 RENAME TO workers;
CREATE INDEX workers_village_idx ON workers(village_id);

CREATE TABLE build_site_blocks_v13 (
    site_id INTEGER NOT NULL REFERENCES build_sites(id) ON DELETE CASCADE,
    ordinal INTEGER NOT NULL,
    world_uuid TEXT NOT NULL,
    x INTEGER NOT NULL,
    y INTEGER NOT NULL,
    z INTEGER NOT NULL,
    block_data TEXT NOT NULL,
    state TEXT NOT NULL CHECK (state IN ('OPEN', 'RESERVED', 'BUILT', 'BLOCKED')),
    source TEXT CHECK (source IN ('MANUAL', 'HAMMER', 'FAWE', 'BUILDER') OR source IS NULL),
    actor_uuid TEXT,
    contribution_recorded INTEGER NOT NULL DEFAULT 0 CHECK (contribution_recorded IN (0, 1)),
    updated_at INTEGER NOT NULL,
    PRIMARY KEY (site_id, ordinal),
    UNIQUE (site_id, world_uuid, x, y, z)
);

INSERT INTO build_site_blocks_v13(site_id, ordinal, world_uuid, x, y, z, block_data, state, source,
                                  actor_uuid, contribution_recorded, updated_at)
SELECT site_id, ordinal, world_uuid, x, y, z, block_data, state, source,
       actor_uuid, contribution_recorded, updated_at FROM build_site_blocks;

DROP TABLE build_site_blocks;
ALTER TABLE build_site_blocks_v13 RENAME TO build_site_blocks;
CREATE INDEX build_site_blocks_state_idx ON build_site_blocks(site_id, state, y, ordinal);

CREATE TABLE builder_assignments (
    site_id INTEGER PRIMARY KEY REFERENCES build_sites(id) ON DELETE CASCADE,
    worker_id INTEGER NOT NULL UNIQUE REFERENCES workers(id) ON DELETE CASCADE,
    assigned_by TEXT NOT NULL,
    assigned_at INTEGER NOT NULL
);

CREATE TABLE builder_workplaces (
    building_id INTEGER PRIMARY KEY REFERENCES buildings(id) ON DELETE CASCADE,
    auto_enabled INTEGER NOT NULL DEFAULT 0 CHECK (auto_enabled IN (0, 1)),
    updated_by TEXT,
    updated_at INTEGER NOT NULL
);
