-- Identity tables for accounts, 8-step onboarding, locale / region preference,
-- and session token hashes. Applied with search_path set to the target schema.
-- OTP challenges, rate limits, and idempotency records are not stored here.
-- Widening step_id does not delete or rewrite answers already stored.

CREATE TABLE IF NOT EXISTS identity_accounts (
    user_id TEXT PRIMARY KEY,
    phone_region TEXT NOT NULL,
    phone_national TEXT NOT NULL,
    locale TEXT NOT NULL,
    region_pref TEXT NOT NULL,
    has_first_pack BOOLEAN NOT NULL DEFAULT FALSE,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    UNIQUE (phone_region, phone_national),
    CHECK (phone_region IN ('+86', '+852')),
    CHECK (region_pref IN ('+86', '+852')),
    CHECK (locale IN ('zh-Hans', 'zh-Hant'))
);

CREATE TABLE IF NOT EXISTS identity_onboarding_answers (
    user_id TEXT NOT NULL REFERENCES identity_accounts (user_id),
    step_id TEXT NOT NULL,
    answer TEXT NOT NULL,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    PRIMARY KEY (user_id, step_id),
    CONSTRAINT identity_onboarding_answers_step_id_check CHECK (step_id IN ('nickname', 'avatar', 'age', 'study_or_work', 'identity', 'how_to_address', 'exam_track', 'daily_time')),
    CHECK (char_length(answer) > 0)
);

-- Databases created before avatar keep the old step_id check. Replace only that
-- check. Existing answer rows stay; nothing here forces a step to be rewritten.
DO $$
DECLARE
    constraint_name text;
BEGIN
    -- Materialize this schema's checks before pg_get_constraintdef. That
    -- function opens the constraint's table, and a parallel test dropping
    -- another schema can otherwise fail the scan with
    -- "could not open relation with OID".
    FOR constraint_name IN
        WITH mine AS MATERIALIZED (
            SELECT con.oid, con.conname
            FROM pg_constraint con
            JOIN pg_class rel ON rel.oid = con.conrelid
            JOIN pg_namespace nsp ON nsp.oid = rel.relnamespace
            WHERE nsp.nspname = current_schema()
              AND rel.relname = 'identity_onboarding_answers'
              AND con.contype = 'c'
        )
        SELECT mine.conname
        FROM mine
        WHERE pg_get_constraintdef(mine.oid) ILIKE '%step_id%'
    LOOP
        EXECUTE format('ALTER TABLE identity_onboarding_answers DROP CONSTRAINT %I', constraint_name);
    END LOOP;
END $$;

ALTER TABLE identity_onboarding_answers
    ADD CONSTRAINT identity_onboarding_answers_step_id_check
    CHECK (step_id IN ('nickname', 'avatar', 'age', 'study_or_work', 'identity', 'how_to_address', 'exam_track', 'daily_time'));

CREATE TABLE IF NOT EXISTS identity_sessions (
    session_id TEXT PRIMARY KEY,
    user_id TEXT NOT NULL REFERENCES identity_accounts (user_id),
    access_hash BYTEA NOT NULL UNIQUE,
    refresh_hash BYTEA NOT NULL UNIQUE,
    access_expiry TIMESTAMPTZ NOT NULL,
    refresh_expiry TIMESTAMPTZ NOT NULL,
    CHECK (octet_length(access_hash) = 32),
    CHECK (octet_length(refresh_hash) = 32)
);
