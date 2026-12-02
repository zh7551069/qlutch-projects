-- Catalog profiles and chat submissions for qh-9.
-- Applied with search_path set to the target schema.

CREATE TABLE IF NOT EXISTS engage_records (
    kind TEXT NOT NULL,
    id TEXT NOT NULL,
    user_id TEXT NOT NULL DEFAULT '',
    payload JSONB NOT NULL,
    PRIMARY KEY (kind, id)
);

CREATE INDEX IF NOT EXISTS engage_records_user
    ON engage_records (user_id, kind);
