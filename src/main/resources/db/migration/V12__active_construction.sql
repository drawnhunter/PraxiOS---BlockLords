CREATE TABLE build_site_blocks (
    site_id INTEGER NOT NULL REFERENCES build_sites(id) ON DELETE CASCADE,
    ordinal INTEGER NOT NULL,
    world_uuid TEXT NOT NULL,
    x INTEGER NOT NULL,
    y INTEGER NOT NULL,
    z INTEGER NOT NULL,
    block_data TEXT NOT NULL,
    state TEXT NOT NULL CHECK (state IN ('OPEN', 'RESERVED', 'BUILT', 'BLOCKED')),
    source TEXT CHECK (source IN ('MANUAL', 'HAMMER', 'FAWE') OR source IS NULL),
    actor_uuid TEXT,
    contribution_recorded INTEGER NOT NULL DEFAULT 0 CHECK (contribution_recorded IN (0, 1)),
    updated_at INTEGER NOT NULL,
    PRIMARY KEY (site_id, ordinal),
    UNIQUE (site_id, world_uuid, x, y, z)
);

CREATE INDEX build_site_blocks_state_idx ON build_site_blocks(site_id, state, y, ordinal);

CREATE TABLE build_site_material_baseline (
    site_id INTEGER NOT NULL REFERENCES build_sites(id) ON DELETE CASCADE,
    resource TEXT NOT NULL,
    amount INTEGER NOT NULL CHECK (amount >= 0),
    PRIMARY KEY (site_id, resource)
);
