CREATE TABLE IF NOT EXISTS ml_gift_deliveries (
    serial INTEGER PRIMARY KEY AUTOINCREMENT,
    actor INTEGER NOT NULL,
    target INTEGER NOT NULL,
    operation_id TEXT NOT NULL,
    gift_id TEXT NOT NULL REFERENCES ml_gifts(id),
    model_id TEXT,
    title TEXT,
    source_slug TEXT,
    created_at INTEGER NOT NULL,
    UNIQUE (actor, operation_id),
    CHECK (actor > 0 AND target > 0 AND actor <> target)
);

CREATE INDEX IF NOT EXISTS ml_gift_deliveries_chat ON ml_gift_deliveries(actor, target, serial DESC);

CREATE TRIGGER IF NOT EXISTS ml_gift_delivery_create
AFTER INSERT ON ml_gift_deliveries WHEN NEW.model_id IS NOT NULL
BEGIN
    SELECT CASE WHEN NOT EXISTS (
        SELECT 1 FROM ml_gift_models WHERE id = NEW.model_id
    ) THEN RAISE(ABORT, 'bad_model') END;
    SELECT CASE WHEN EXISTS (
        SELECT 1 FROM ml_gift_models WHERE id = NEW.model_id AND edition_size IS NOT NULL AND issued >= edition_size
    ) THEN RAISE(ABORT, 'sold_out') END;
    UPDATE ml_gift_models SET issued = issued + 1 WHERE id = NEW.model_id AND edition_size IS NOT NULL;
    INSERT INTO ml_gifts(id, model_id, owner_id, maker_id, title, source_slug, edition_number, created_at)
        SELECT NEW.gift_id, id, NEW.target, NEW.actor, NEW.title, NEW.source_slug,
            CASE WHEN edition_size IS NOT NULL THEN issued END, NEW.created_at
        FROM ml_gift_models WHERE id = NEW.model_id;
END;

CREATE TRIGGER IF NOT EXISTS ml_gift_delivery_transfer
AFTER INSERT ON ml_gift_operations WHEN NEW.kind = 'send'
BEGIN
    INSERT INTO ml_gift_deliveries(actor, target, operation_id, gift_id, created_at)
        VALUES (NEW.actor, NEW.target, NEW.operation_id, NEW.gift_id, NEW.created_at);
END;
