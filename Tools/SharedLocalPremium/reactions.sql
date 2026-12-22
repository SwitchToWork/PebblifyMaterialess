CREATE TABLE IF NOT EXISTS local_reactions (
    actor INTEGER NOT NULL,
    peer INTEGER NOT NULL,
    message_key TEXT NOT NULL,
    emoji TEXT NOT NULL,
    updated_at INTEGER NOT NULL,
    PRIMARY KEY (actor, peer, message_key)
);
