CREATE TABLE IF NOT EXISTS registration_requests (id TEXT PRIMARY KEY,name TEXT NOT NULL,dept TEXT NOT NULL,cohort TEXT NOT NULL,salt TEXT NOT NULL,hash TEXT NOT NULL,requested INTEGER NOT NULL,status TEXT NOT NULL DEFAULT 'Pending',reviewer TEXT,reviewed INTEGER);
CREATE INDEX IF NOT EXISTS registration_status_scope ON registration_requests(status,dept,cohort);
