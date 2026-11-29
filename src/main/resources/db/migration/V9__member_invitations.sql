CREATE TABLE member_invitations (
    id INTEGER PRIMARY KEY AUTOINCREMENT,
    village_id INTEGER NOT NULL REFERENCES villages(id) ON DELETE CASCADE,
    player_uuid TEXT NOT NULL,
    invited_by TEXT NOT NULL,
    role TEXT NOT NULL CHECK (role IN ('BUERGER', 'ASYL')),
    status TEXT NOT NULL DEFAULT 'PENDING' CHECK (status IN ('PENDING', 'ACCEPTED', 'DECLINED', 'REVOKED')),
    created_at INTEGER NOT NULL,
    decided_at INTEGER
);

CREATE UNIQUE INDEX member_invitations_pending_unique
    ON member_invitations(village_id, player_uuid)
    WHERE status = 'PENDING';

CREATE INDEX member_invitations_player_idx
    ON member_invitations(player_uuid, status);

CREATE INDEX member_invitations_village_idx
    ON member_invitations(village_id, status);
