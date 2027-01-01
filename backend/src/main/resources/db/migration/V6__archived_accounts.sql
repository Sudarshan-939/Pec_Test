CREATE TABLE IF NOT EXISTS archived_accounts (user_id TEXT PRIMARY KEY, archived_by TEXT NOT NULL, archived_at BIGINT NOT NULL);
