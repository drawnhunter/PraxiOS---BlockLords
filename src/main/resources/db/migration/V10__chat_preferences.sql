CREATE TABLE player_chat_preferences (
    player_uuid TEXT PRIMARY KEY,
    village_id INTEGER NOT NULL REFERENCES villages(id) ON DELETE CASCADE,
    updated_at INTEGER NOT NULL
);

CREATE INDEX player_chat_preferences_village_idx
    ON player_chat_preferences(village_id);
