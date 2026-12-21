CREATE TABLE IF NOT EXISTS ml_gift_admin_drafts (
    admin_id INTEGER PRIMARY KEY,
    message_id INTEGER NOT NULL,
    code TEXT NOT NULL,
    kind TEXT NOT NULL CHECK (kind IN ('credit', 'issue', 'series')),
    state TEXT NOT NULL CHECK (state IN ('input', 'confirm', 'done', 'cancelled')),
    expires_at INTEGER NOT NULL,
    target INTEGER,
    amount INTEGER,
    model_id TEXT,
    title TEXT,
    icon TEXT,
    price INTEGER,
    edition_size INTEGER
);

CREATE TRIGGER IF NOT EXISTS ml_gift_admin_credit
AFTER UPDATE OF state ON ml_gift_admin_drafts
WHEN OLD.state = 'confirm' AND NEW.state = 'done' AND NEW.kind = 'credit'
BEGIN
    SELECT CASE WHEN NEW.amount + COALESCE((
        SELECT balance FROM ml_gift_accounts WHERE user_id = NEW.target
    ), 0) + CASE WHEN EXISTS (
        SELECT 1 FROM ml_gift_operations WHERE actor = NEW.target AND operation_id = 'welcome'
    ) THEN 0 ELSE 100 END > 1000000000 THEN RAISE(ABORT, 'balance_limit') END;
    INSERT INTO ml_gift_operations (actor, operation_id, kind, target, credit, created_at)
        VALUES (0, 'bot-' || NEW.code, 'credit', NEW.target, NEW.amount, unixepoch());
END;

CREATE TRIGGER IF NOT EXISTS ml_gift_admin_issue
AFTER UPDATE OF state ON ml_gift_admin_drafts
WHEN OLD.state = 'confirm' AND NEW.state = 'done' AND NEW.kind = 'issue'
BEGIN
    SELECT CASE WHEN NOT EXISTS (
        SELECT 1 FROM ml_gift_models WHERE id = NEW.model_id AND price > 0 AND edition_size IS NOT NULL
    ) THEN RAISE(ABORT, 'bad_model') END;
    SELECT CASE WHEN EXISTS (
        SELECT 1 FROM ml_gift_models WHERE id = NEW.model_id AND issued >= edition_size
    ) THEN RAISE(ABORT, 'sold_out') END;
    UPDATE ml_gift_models SET issued = issued + 1 WHERE id = NEW.model_id;
    INSERT INTO ml_gifts (id, model_id, owner_id, maker_id, edition_number, created_at)
        SELECT 'g' || NEW.admin_id || '-' || NEW.code, id, NEW.target, NEW.admin_id, issued, unixepoch()
        FROM ml_gift_models WHERE id = NEW.model_id;
END;

CREATE TRIGGER IF NOT EXISTS ml_gift_admin_series
AFTER UPDATE OF state ON ml_gift_admin_drafts
WHEN OLD.state = 'confirm' AND NEW.state = 'done' AND NEW.kind = 'series'
BEGIN
    SELECT CASE WHEN EXISTS (
        SELECT 1 FROM ml_gift_models WHERE id = NEW.model_id
    ) THEN RAISE(ABORT, 'model_exists') END;
    INSERT INTO ml_gift_models (id, title, icon, price, edition_size)
        VALUES (NEW.model_id, NEW.title, NEW.icon, NEW.price, NEW.edition_size);
END;

CREATE TABLE IF NOT EXISTS ml_gift_telegram_transfers (
    admin_id INTEGER NOT NULL,
    connection_id TEXT NOT NULL,
    owned_gift_id TEXT NOT NULL,
    message_id INTEGER NOT NULL,
    code TEXT UNIQUE NOT NULL,
    target INTEGER NOT NULL,
    fee INTEGER NOT NULL,
    expires_at INTEGER NOT NULL,
    state TEXT NOT NULL CHECK (state IN ('confirm', 'sending', 'done', 'failed', 'unknown', 'cancelled')),
    PRIMARY KEY (admin_id, connection_id, owned_gift_id)
);

CREATE TABLE IF NOT EXISTS ml_gift_telegram_connections (
    admin_id INTEGER PRIMARY KEY,
    connection_id TEXT NOT NULL
);
