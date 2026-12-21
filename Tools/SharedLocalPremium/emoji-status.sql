CREATE TABLE IF NOT EXISTS profile_emoji_statuses (
    telegram_user_id INTEGER PRIMARY KEY REFERENCES profiles(telegram_user_id) ON DELETE CASCADE,
    emoji_status_id TEXT NOT NULL,
    emoji_status_until INTEGER
);
