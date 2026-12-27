-- Knowledge packs, material metadata, import jobs, skip records, and
-- idempotency keys. Material bytes are not stored here.
-- Map nodes, prefetch stems, and usage rows are added for the import worker.
-- Applied with search_path set to the target schema.

CREATE TABLE IF NOT EXISTS knowledge_packs (
    pack_id TEXT PRIMARY KEY,
    user_id TEXT NOT NULL,
    title TEXT NOT NULL DEFAULT '',
    created_at TIMESTAMPTZ NOT NULL DEFAULT now()
);

ALTER TABLE knowledge_packs ADD COLUMN IF NOT EXISTS title TEXT NOT NULL DEFAULT '';

CREATE TABLE IF NOT EXISTS knowledge_materials (
    material_id TEXT PRIMARY KEY,
    pack_id TEXT NOT NULL REFERENCES knowledge_packs (pack_id),
    user_id TEXT NOT NULL,
    source TEXT NOT NULL,
    content_type TEXT NOT NULL,
    byte_size BIGINT NOT NULL,
    filename TEXT,
    object_key TEXT NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    CHECK (source IN ('camera', 'file', 'paste_note')),
    CHECK (byte_size > 0),
    CHECK (char_length(object_key) > 0)
);

CREATE TABLE IF NOT EXISTS knowledge_jobs (
    job_id TEXT PRIMARY KEY,
    pack_id TEXT NOT NULL REFERENCES knowledge_packs (pack_id),
    material_id TEXT NOT NULL REFERENCES knowledge_materials (material_id),
    user_id TEXT NOT NULL,
    source TEXT NOT NULL,
    status TEXT NOT NULL,
    progress_message TEXT,
    learning_mode TEXT,
    failure_code TEXT,
    failure_message TEXT,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    CHECK (source IN ('camera', 'file', 'paste_note')),
    CHECK (status IN ('accepted', 'running', 'map_ready', 'failed_retryable', 'failed_terminal'))
);

CREATE UNIQUE INDEX IF NOT EXISTS knowledge_jobs_one_active
    ON knowledge_jobs (pack_id)
    WHERE status IN ('accepted', 'running');

CREATE TABLE IF NOT EXISTS knowledge_first_pack_skips (
    user_id TEXT PRIMARY KEY,
    skipped_at TIMESTAMPTZ NOT NULL
);

CREATE TABLE IF NOT EXISTS knowledge_idempotency (
    user_id TEXT NOT NULL,
    op TEXT NOT NULL,
    idem_key TEXT NOT NULL,
    body_hash BYTEA NOT NULL,
    job_id TEXT,
    err_code TEXT,
    err_details JSONB,
    expires_at TIMESTAMPTZ NOT NULL,
    PRIMARY KEY (user_id, op, idem_key),
    CHECK (op IN ('import', 'skip')),
    CHECK (octet_length(body_hash) = 32)
);

CREATE TABLE IF NOT EXISTS knowledge_map_nodes (
    node_id TEXT PRIMARY KEY,
    pack_id TEXT NOT NULL REFERENCES knowledge_packs (pack_id),
    job_id TEXT NOT NULL REFERENCES knowledge_jobs (job_id),
    parent_id TEXT,
    kind TEXT NOT NULL,
    title TEXT NOT NULL,
    position INT NOT NULL,
    crystal_state TEXT,
    practice_card_count INT NOT NULL DEFAULT 0,
    material_id TEXT,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    CHECK (kind IN ('catalog', 'chapter', 'point')),
    CHECK (char_length(title) > 0),
    CHECK (char_length(title) <= 80),
    CHECK (position >= 0),
    CHECK (crystal_state IS NULL OR crystal_state IN ('unlearned', 'dusty', 'half_cleared', 'mastered')),
    CHECK (practice_card_count >= 0)
);

CREATE INDEX IF NOT EXISTS knowledge_map_nodes_pack
    ON knowledge_map_nodes (pack_id, position);

-- Existing databases created before the pack page still need the crystal columns.
-- CREATE TABLE IF NOT EXISTS does not add columns to a table that is already there.
ALTER TABLE knowledge_map_nodes ADD COLUMN IF NOT EXISTS crystal_state TEXT;
ALTER TABLE knowledge_map_nodes ADD COLUMN IF NOT EXISTS practice_card_count INT NOT NULL DEFAULT 0;
ALTER TABLE knowledge_map_nodes ADD COLUMN IF NOT EXISTS material_id TEXT;
UPDATE knowledge_map_nodes SET crystal_state = 'unlearned' WHERE kind = 'point' AND crystal_state IS NULL;

CREATE TABLE IF NOT EXISTS knowledge_prefetch (
    prefetch_id TEXT PRIMARY KEY,
    pack_id TEXT NOT NULL REFERENCES knowledge_packs (pack_id),
    job_id TEXT NOT NULL REFERENCES knowledge_jobs (job_id),
    node_id TEXT NOT NULL,
    position INT NOT NULL,
    stem TEXT NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    CHECK (char_length(stem) > 0),
    CHECK (char_length(stem) <= 80),
    CHECK (position >= 0)
);

CREATE TABLE IF NOT EXISTS knowledge_usage_ledger (
    entry_id TEXT PRIMARY KEY,
    scene_code TEXT NOT NULL,
    subclass TEXT NOT NULL,
    tier TEXT NOT NULL,
    cache_hit BOOLEAN NOT NULL,
    success BOOLEAN NOT NULL,
    retry_index INT NOT NULL,
    tokens INT NOT NULL,
    metric_kind TEXT NOT NULL,
    metric_value INT NOT NULL,
    pack_id TEXT NOT NULL,
    job_id TEXT NOT NULL,
    template_version TEXT NOT NULL DEFAULT '',
    caller TEXT NOT NULL,
    fingerprint TEXT NOT NULL DEFAULT '',
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    CHECK (scene_code IN ('S01', 'S02')),
    CHECK (char_length(subclass) > 0),
    CHECK (subclass <> '其他'),
    CHECK (caller = 'learner'),
    CHECK (retry_index >= 0),
    CHECK (tokens >= 0),
    CHECK (metric_value >= 0),
    CHECK (char_length(pack_id) > 0),
    CHECK (char_length(job_id) > 0),
    CHECK (char_length(tier) > 0)
);

CREATE INDEX IF NOT EXISTS knowledge_usage_ledger_scene
    ON knowledge_usage_ledger (scene_code, subclass, cache_hit);

-- Recording notes are a separate material and job space from A4 imports.
-- source stays recording; success status is notes_ready. These tables do not
-- flip has_first_pack and are not readable through knowledge_jobs.

CREATE TABLE IF NOT EXISTS knowledge_recording_materials (
    material_id TEXT PRIMARY KEY,
    pack_id TEXT NOT NULL REFERENCES knowledge_packs (pack_id),
    user_id TEXT NOT NULL,
    source TEXT NOT NULL,
    content_type TEXT NOT NULL,
    byte_size BIGINT NOT NULL,
    filename TEXT,
    object_key TEXT NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    CHECK (source = 'recording'),
    CHECK (content_type IN ('audio/mp4', 'audio/x-m4a', 'audio/aac')),
    CHECK (byte_size > 0),
    CHECK (char_length(object_key) > 0)
);

CREATE TABLE IF NOT EXISTS knowledge_recording_jobs (
    job_id TEXT PRIMARY KEY,
    pack_id TEXT NOT NULL REFERENCES knowledge_packs (pack_id),
    material_id TEXT NOT NULL REFERENCES knowledge_recording_materials (material_id),
    user_id TEXT NOT NULL,
    source TEXT NOT NULL,
    status TEXT NOT NULL,
    progress_message TEXT,
    learning_mode TEXT,
    failure_code TEXT,
    failure_message TEXT,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    CHECK (source = 'recording'),
    CHECK (status IN ('accepted', 'running', 'notes_ready', 'failed_retryable', 'failed_terminal'))
);

CREATE UNIQUE INDEX IF NOT EXISTS knowledge_recording_jobs_one_active
    ON knowledge_recording_jobs (pack_id)
    WHERE status IN ('accepted', 'running');

CREATE TABLE IF NOT EXISTS knowledge_recording_idempotency (
    user_id TEXT NOT NULL,
    op TEXT NOT NULL,
    idem_key TEXT NOT NULL,
    body_hash BYTEA NOT NULL,
    job_id TEXT,
    err_code TEXT,
    err_details JSONB,
    expires_at TIMESTAMPTZ NOT NULL,
    PRIMARY KEY (user_id, op, idem_key),
    CHECK (op = 'notes'),
    CHECK (octet_length(body_hash) = 32)
);

-- qh-12 practice cards, generation jobs, sessions, daily limits, and focus cooldown.
-- These tables are not the read-only practice-cards list schema and do not store
-- next-review fields.

CREATE TABLE IF NOT EXISTS knowledge_practice_cards (
    card_id TEXT PRIMARY KEY,
    pack_id TEXT NOT NULL REFERENCES knowledge_packs (pack_id),
    node_id TEXT NOT NULL,
    position INT NOT NULL,
    card_type TEXT NOT NULL,
    type_label TEXT NOT NULL,
    stem TEXT NOT NULL,
    options JSONB NOT NULL,
    correct_option_ids JSONB NOT NULL,
    explanation TEXT NOT NULL DEFAULT '',
    CHECK (card_type IN ('single_choice', 'multiple_choice', 'true_false')),
    CHECK (position >= 0),
    CHECK (char_length(stem) > 0)
);

CREATE INDEX IF NOT EXISTS knowledge_practice_cards_node
    ON knowledge_practice_cards (pack_id, node_id, position, card_id);

CREATE TABLE IF NOT EXISTS knowledge_practice_gen_jobs (
    job_id TEXT PRIMARY KEY,
    pack_id TEXT NOT NULL REFERENCES knowledge_packs (pack_id),
    user_id TEXT NOT NULL,
    status TEXT NOT NULL,
    node_filter TEXT NOT NULL DEFAULT '',
    node_counts JSONB NOT NULL,
    failure_code TEXT,
    failure_message TEXT,
    progress_message TEXT,
    background BOOLEAN NOT NULL DEFAULT FALSE,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    CHECK (status IN ('accepted', 'running', 'succeeded', 'failed_retryable', 'failed_terminal'))
);

ALTER TABLE knowledge_practice_gen_jobs ADD COLUMN IF NOT EXISTS progress_message TEXT;
ALTER TABLE knowledge_practice_gen_jobs ADD COLUMN IF NOT EXISTS background BOOLEAN NOT NULL DEFAULT FALSE;

-- Only foreground jobs take the per-pack active slot; background batches may
-- run while the page is open and never block a new foreground request.
DROP INDEX IF EXISTS knowledge_practice_gen_one_active;
CREATE UNIQUE INDEX IF NOT EXISTS knowledge_practice_gen_one_active
    ON knowledge_practice_gen_jobs (pack_id)
    WHERE status IN ('accepted', 'running') AND background = FALSE;

CREATE TABLE IF NOT EXISTS knowledge_practice_sessions (
    session_id TEXT PRIMARY KEY,
    user_id TEXT NOT NULL,
    pack_id TEXT NOT NULL,
    node_id TEXT NOT NULL,
    status TEXT NOT NULL,
    payload JSONB NOT NULL,
    CHECK (status IN ('in_progress', 'focus_exhausted', 'completed'))
);

CREATE UNIQUE INDEX IF NOT EXISTS knowledge_practice_sessions_one_open
    ON knowledge_practice_sessions (user_id)
    WHERE status <> 'completed';

CREATE TABLE IF NOT EXISTS knowledge_practice_quota (
    user_id TEXT NOT NULL,
    day_key TEXT NOT NULL,
    practice_used INT NOT NULL DEFAULT 0,
    hint_used INT NOT NULL DEFAULT 0,
    solution_used INT NOT NULL DEFAULT 0,
    PRIMARY KEY (user_id, day_key),
    CHECK (practice_used >= 0),
    CHECK (hint_used >= 0),
    CHECK (solution_used >= 0)
);

CREATE TABLE IF NOT EXISTS knowledge_practice_focus (
    user_id TEXT PRIMARY KEY,
    ends_at TIMESTAMPTZ NOT NULL
);

CREATE TABLE IF NOT EXISTS knowledge_practice_idem (
    user_id TEXT NOT NULL,
    op TEXT NOT NULL,
    idem_key TEXT NOT NULL,
    body_hash BYTEA NOT NULL,
    status_code INT NOT NULL,
    response JSONB NOT NULL,
    expires_at TIMESTAMPTZ NOT NULL,
    PRIMARY KEY (user_id, op, idem_key),
    CHECK (octet_length(body_hash) = 32)
);


-- quiz-rebuild economy wallet + ledger (v0.1.2-C)
CREATE TABLE IF NOT EXISTS knowledge_economy_wallets (
    user_id TEXT PRIMARY KEY,
    payload JSONB NOT NULL
);

CREATE TABLE IF NOT EXISTS knowledge_economy_ledger (
    entry_id TEXT PRIMARY KEY,
    user_id TEXT NOT NULL,
    source TEXT NOT NULL,
    dedupe_key TEXT NOT NULL,
    payload JSONB NOT NULL,
    UNIQUE (user_id, source, dedupe_key)
);


CREATE TABLE IF NOT EXISTS prompt_templates (
    template_id TEXT PRIMARY KEY,
    kind TEXT NOT NULL,
    template_key TEXT NOT NULL,
    title TEXT NOT NULL,
    body TEXT NOT NULL,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    UNIQUE (kind, template_key),
    CHECK (kind IN ('scene', 'learning_mode')),
    CHECK (char_length(template_key) > 0),
    CHECK (char_length(body) > 0)
);

ALTER TABLE prompt_templates ADD COLUMN IF NOT EXISTS body_source TEXT NOT NULL DEFAULT 'legacy';

CREATE TABLE IF NOT EXISTS prompt_template_versions (
    version_id TEXT PRIMARY KEY,
    template_id TEXT NOT NULL,
    version_no INT NOT NULL,
    title TEXT NOT NULL,
    body TEXT NOT NULL,
    source TEXT NOT NULL,
    rolled_back_from_version_no INT,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    UNIQUE (template_id, version_no),
    CHECK (source IN ('save', 'rollback', 'seed')),
    CHECK (version_no > 0),
    CHECK (char_length(body) > 0),
    CHECK (char_length(title) > 0)
);

CREATE INDEX IF NOT EXISTS prompt_template_versions_template_id_idx
  ON prompt_template_versions (template_id, version_no DESC);

CREATE TABLE IF NOT EXISTS practice_reward_settings (
    setting_key TEXT PRIMARY KEY,
    setting_value JSONB NOT NULL,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now()
);

-- Step-by-step AI tutor courses (pack-level chat entry vs knowledge-map node entry).
-- node_id empty string means the chat-page pack-level course; a non-empty node_id is the map-node course.
CREATE TABLE IF NOT EXISTS knowledge_step_courses (
    course_id TEXT PRIMARY KEY,
    user_id TEXT NOT NULL,
    pack_id TEXT NOT NULL,
    node_id TEXT NOT NULL DEFAULT '',
    course_title TEXT NOT NULL DEFAULT '',
    content_json JSONB NOT NULL,
    ask_log_json JSONB NOT NULL DEFAULT '[]'::jsonb,
    created_at TIMESTAMPTZ NOT NULL,
    updated_at TIMESTAMPTZ NOT NULL
);

CREATE UNIQUE INDEX IF NOT EXISTS knowledge_step_courses_user_pack_node
    ON knowledge_step_courses (user_id, pack_id, node_id);

ALTER TABLE knowledge_step_courses ADD COLUMN IF NOT EXISTS accent_color TEXT NOT NULL DEFAULT '';
ALTER TABLE knowledge_step_courses ADD COLUMN IF NOT EXISTS deleted_step_indexes JSONB NOT NULL DEFAULT '[]'::jsonb;
ALTER TABLE knowledge_step_courses ADD COLUMN IF NOT EXISTS progress_json JSONB NOT NULL DEFAULT '{}'::jsonb;
ALTER TABLE knowledge_step_courses ADD COLUMN IF NOT EXISTS answer_results_json JSONB NOT NULL DEFAULT '{}'::jsonb;
ALTER TABLE knowledge_step_courses ADD COLUMN IF NOT EXISTS deleted_at TIMESTAMPTZ;



ALTER TABLE knowledge_packs ADD COLUMN IF NOT EXISTS parent_pack_id TEXT NOT NULL DEFAULT '';

CREATE TABLE IF NOT EXISTS knowledge_practice_card_stars (
    user_id TEXT NOT NULL,
    pack_id TEXT NOT NULL,
    card_id TEXT NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    PRIMARY KEY (user_id, card_id)
);

CREATE TABLE IF NOT EXISTS knowledge_material_texts (
    material_id TEXT PRIMARY KEY,
    body TEXT NOT NULL,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE TABLE IF NOT EXISTS knowledge_import_settings (
    job_id TEXT PRIMARY KEY,
    target_cards INTEGER,
    ai_instruction TEXT NOT NULL DEFAULT '',
    keep_original BOOLEAN NOT NULL DEFAULT FALSE
);

CREATE TABLE IF NOT EXISTS knowledge_job_thinking (
    job_id TEXT PRIMARY KEY,
    thinking_steps JSONB NOT NULL DEFAULT '[]'::jsonb
);

