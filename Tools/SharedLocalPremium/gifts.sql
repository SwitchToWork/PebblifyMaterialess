CREATE TABLE IF NOT EXISTS ml_gift_models (
    id TEXT PRIMARY KEY,
    title TEXT NOT NULL,
    icon TEXT NOT NULL,
    price INTEGER NOT NULL CHECK (price >= 0),
    edition_size INTEGER CHECK (edition_size > 0),
    issued INTEGER NOT NULL DEFAULT 0 CHECK (issued >= 0),
    CHECK (edition_size IS NULL OR issued <= edition_size)
);

INSERT OR IGNORE INTO ml_gift_models (id, title, icon, price, edition_size) VALUES
    ('comet', 'Comet', '☄️', 0, NULL),
    ('flower', 'Flower', '🌸', 0, NULL),
    ('moon', 'Moon', '🌙', 0, NULL),
    ('aurora', 'Aurora', '🌌', 60, 250),
    ('prism', 'Prism', '💎', 150, 100);

CREATE TABLE IF NOT EXISTS ml_gift_accounts (
    user_id INTEGER PRIMARY KEY,
    balance INTEGER NOT NULL DEFAULT 0 CHECK (balance BETWEEN 0 AND 1000000000)
);

CREATE TABLE IF NOT EXISTS ml_gifts (
    serial INTEGER PRIMARY KEY AUTOINCREMENT,
    id TEXT UNIQUE NOT NULL,
    model_id TEXT NOT NULL REFERENCES ml_gift_models(id),
    owner_id INTEGER NOT NULL,
    maker_id INTEGER NOT NULL,
    title TEXT,
    source_slug TEXT,
    edition_number INTEGER,
    created_at INTEGER NOT NULL
);
CREATE INDEX IF NOT EXISTS ml_gifts_owner ON ml_gifts(owner_id, serial DESC);

CREATE TABLE IF NOT EXISTS ml_gift_showcase (
    user_id INTEGER PRIMARY KEY,
    gift_id TEXT NOT NULL REFERENCES ml_gifts(id) ON DELETE CASCADE
);

CREATE TABLE IF NOT EXISTS ml_gift_operations (
    actor INTEGER NOT NULL,
    operation_id TEXT NOT NULL,
    kind TEXT NOT NULL CHECK (kind IN ('mint', 'buy', 'send', 'wear', 'remove', 'credit')),
    gift_id TEXT,
    model_id TEXT,
    target INTEGER,
    title TEXT,
    source_slug TEXT,
    credit INTEGER,
    created_at INTEGER NOT NULL,
    PRIMARY KEY (actor, operation_id)
);

CREATE TABLE IF NOT EXISTS ml_gift_ledger (
    serial INTEGER PRIMARY KEY AUTOINCREMENT,
    user_id INTEGER NOT NULL,
    delta INTEGER NOT NULL,
    reason TEXT NOT NULL,
    reference TEXT NOT NULL,
    created_at INTEGER NOT NULL
);
CREATE INDEX IF NOT EXISTS ml_gift_ledger_user ON ml_gift_ledger(user_id, serial DESC);

CREATE TRIGGER IF NOT EXISTS ml_gift_credit AFTER INSERT ON ml_gift_operations WHEN NEW.kind = 'credit'
BEGIN
    SELECT CASE WHEN NEW.target IS NULL OR NEW.target <= 0 OR NEW.credit IS NULL OR NEW.credit <= 0
        THEN RAISE(ABORT, 'bad_credit') END;
    INSERT OR IGNORE INTO ml_gift_accounts(user_id) VALUES (NEW.target);
    UPDATE ml_gift_accounts SET balance = balance + NEW.credit WHERE user_id = NEW.target;
    INSERT INTO ml_gift_ledger(user_id, delta, reason, reference, created_at)
        VALUES (NEW.target, NEW.credit, 'credit', NEW.operation_id, NEW.created_at);
END;

CREATE TRIGGER IF NOT EXISTS ml_gift_issue AFTER INSERT ON ml_gift_operations WHEN NEW.kind IN ('mint', 'buy')
BEGIN
    SELECT CASE WHEN NOT EXISTS (
        SELECT 1 FROM ml_gift_models WHERE id = NEW.model_id
            AND ((price = 0 AND NEW.kind = 'mint') OR (price > 0 AND NEW.kind = 'buy'))
    ) THEN RAISE(ABORT, 'bad_model') END;
    SELECT CASE WHEN NEW.kind = 'buy' AND EXISTS (
        SELECT 1 FROM ml_gift_models WHERE id = NEW.model_id AND edition_size IS NOT NULL AND issued >= edition_size
    ) THEN RAISE(ABORT, 'sold_out') END;
    SELECT CASE WHEN NEW.kind = 'buy' AND
        COALESCE((SELECT balance FROM ml_gift_accounts WHERE user_id = NEW.actor), 0) <
        (SELECT price FROM ml_gift_models WHERE id = NEW.model_id)
        THEN RAISE(ABORT, 'insufficient_points') END;
    UPDATE ml_gift_accounts SET balance = balance - (SELECT price FROM ml_gift_models WHERE id = NEW.model_id)
        WHERE user_id = NEW.actor AND NEW.kind = 'buy';
    INSERT INTO ml_gift_ledger(user_id, delta, reason, reference, created_at)
        SELECT NEW.actor, -price, 'purchase', NEW.gift_id, NEW.created_at FROM ml_gift_models
        WHERE id = NEW.model_id AND NEW.kind = 'buy';
    UPDATE ml_gift_models SET issued = issued + 1 WHERE id = NEW.model_id AND edition_size IS NOT NULL;
    INSERT INTO ml_gifts(id, model_id, owner_id, maker_id, title, source_slug, edition_number, created_at)
        SELECT NEW.gift_id, id, NEW.actor, NEW.actor, NEW.title, NEW.source_slug,
            CASE WHEN edition_size IS NOT NULL THEN issued END, NEW.created_at
        FROM ml_gift_models WHERE id = NEW.model_id;
END;

CREATE TRIGGER IF NOT EXISTS ml_gift_transfer AFTER INSERT ON ml_gift_operations WHEN NEW.kind = 'send'
BEGIN
    SELECT CASE WHEN NEW.target IS NULL OR NEW.target <= 0 OR NEW.target = NEW.actor
        THEN RAISE(ABORT, 'bad_recipient') END;
    SELECT CASE WHEN NOT EXISTS (
        SELECT 1 FROM ml_gifts WHERE id = NEW.gift_id AND owner_id = NEW.actor
    ) THEN RAISE(ABORT, 'not_owner') END;
    DELETE FROM ml_gift_showcase WHERE user_id = NEW.actor AND gift_id = NEW.gift_id;
    UPDATE ml_gifts SET owner_id = NEW.target WHERE id = NEW.gift_id;
END;

CREATE TRIGGER IF NOT EXISTS ml_gift_wear AFTER INSERT ON ml_gift_operations WHEN NEW.kind = 'wear'
BEGIN
    SELECT CASE WHEN NOT EXISTS (SELECT 1 FROM ml_gifts WHERE id = NEW.gift_id AND owner_id = NEW.actor)
        THEN RAISE(ABORT, 'not_owner') END;
    INSERT INTO ml_gift_showcase(user_id, gift_id) VALUES (NEW.actor, NEW.gift_id)
        ON CONFLICT(user_id) DO UPDATE SET gift_id = excluded.gift_id;
END;

CREATE TRIGGER IF NOT EXISTS ml_gift_remove AFTER INSERT ON ml_gift_operations WHEN NEW.kind = 'remove'
BEGIN
    DELETE FROM ml_gift_showcase WHERE user_id = NEW.actor;
END;
