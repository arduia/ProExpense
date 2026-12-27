CREATE TABLE app_meta (
    id INTEGER NOT NULL PRIMARY KEY,
    monthly_budget_cents INTEGER,
    home_currency_code TEXT NOT NULL,
    failed_attempt_count INTEGER NOT NULL,
    lockout_until INTEGER,
    security_answer_hash TEXT,
    security_question_id TEXT,
    biometric_enrolled INTEGER NOT NULL,
    biometric_wrapped_key BLOB,
    display_name TEXT NOT NULL DEFAULT '',
    onboarding_completed INTEGER NOT NULL DEFAULT 0,
    pin_hash TEXT,
    language_tag TEXT NOT NULL DEFAULT 'en',
    default_category_id TEXT,
    theme_mode TEXT NOT NULL DEFAULT 'system',
    stay_unlocked_in_background INTEGER NOT NULL DEFAULT 0,



    sync_connected INTEGER NOT NULL DEFAULT 0,
    sync_account_email TEXT,
    sync_last_synced_at INTEGER,
    week_starts_on TEXT NOT NULL DEFAULT 'region',
    month_starts_on INTEGER NOT NULL DEFAULT 1,

    tax_enabled INTEGER NOT NULL DEFAULT 0,
    tax_basis_points INTEGER,
    tax_category_ids TEXT NOT NULL DEFAULT 'shopping'
);
CREATE TABLE category (
    id TEXT NOT NULL PRIMARY KEY,
    name TEXT NOT NULL,
    is_custom INTEGER NOT NULL DEFAULT 0,
    sort_order INTEGER NOT NULL DEFAULT 0,
    icon_id TEXT NOT NULL DEFAULT '',
    type INTEGER NOT NULL DEFAULT 0,
    color_id TEXT NOT NULL DEFAULT ''
);
CREATE TABLE debt_record (
    id TEXT NOT NULL PRIMARY KEY,
    person_name TEXT NOT NULL,
    amount_cents INTEGER NOT NULL,
    currency_code TEXT NOT NULL,
    direction INTEGER NOT NULL,
    due_epoch_millis INTEGER,
    is_settled INTEGER NOT NULL,
    note TEXT,
    recorded_at INTEGER NOT NULL DEFAULT 0,
    record_as_transaction INTEGER NOT NULL DEFAULT 0,
    updated_at INTEGER NOT NULL DEFAULT 0
);
CREATE TABLE finance_record (
    id TEXT NOT NULL PRIMARY KEY,
    amount_cents INTEGER NOT NULL,
    currency_code TEXT NOT NULL,
    home_amount_cents INTEGER,
    category_id TEXT NOT NULL,
    type INTEGER NOT NULL,
    note TEXT,
    recorded_at INTEGER NOT NULL,
    updated_at INTEGER NOT NULL,
    tag_type TEXT,
    tag_id TEXT,
    integrity_algo TEXT NOT NULL,
    integrity_hash TEXT NOT NULL,
    home_currency_code TEXT,
    wallet_id INTEGER,
    dirty INTEGER NOT NULL DEFAULT 1,
    last_synced_at INTEGER,
    tax_cents INTEGER,
    tax_basis_points INTEGER
);
CREATE TABLE finance_record_tombstone (
    id TEXT NOT NULL PRIMARY KEY,
    year_month TEXT NOT NULL,
    deleted_at INTEGER NOT NULL,
    dirty INTEGER NOT NULL DEFAULT 1
);
CREATE TABLE friend (
    id TEXT NOT NULL PRIMARY KEY,
    name TEXT NOT NULL,
    name_key TEXT NOT NULL UNIQUE,
    avatar_index INTEGER,
    has_photo INTEGER NOT NULL DEFAULT 0,
    phone TEXT,
    email TEXT,
    note TEXT,
    updated_at INTEGER NOT NULL DEFAULT 0
);
CREATE TABLE friend_photo (
    friend_id TEXT NOT NULL PRIMARY KEY REFERENCES friend(id) ON DELETE CASCADE,
    jpeg BLOB NOT NULL
);
CREATE TABLE people_tombstone (
    kind TEXT NOT NULL,
    id TEXT NOT NULL,
    deleted_at INTEGER NOT NULL,
    PRIMARY KEY (kind, id)
);
CREATE TABLE person_alias (
    key_a TEXT NOT NULL,
    key_b TEXT NOT NULL,
    is_same_person INTEGER NOT NULL,
    updated_at INTEGER NOT NULL DEFAULT 0,
    PRIMARY KEY (key_a, key_b)
);
CREATE TABLE plan (
    id TEXT NOT NULL PRIMARY KEY,
    name TEXT NOT NULL,
    name_key TEXT NOT NULL UNIQUE,
    plan_type INTEGER NOT NULL,
    start_date TEXT,
    end_date TEXT,
    currency_code TEXT NOT NULL,
    limit_cents INTEGER,
    trip_currency_code TEXT,
    status INTEGER NOT NULL DEFAULT 0,
    is_archived INTEGER NOT NULL DEFAULT 0,
    created_at INTEGER NOT NULL,
    closed_at INTEGER,
    updated_at INTEGER NOT NULL DEFAULT 0,
    description TEXT
);
CREATE TABLE plan_item (
    id TEXT NOT NULL PRIMARY KEY,
    plan_id TEXT NOT NULL,
    title TEXT NOT NULL,
    priority INTEGER NOT NULL DEFAULT 0,
    expected_cents INTEGER,
    bought INTEGER NOT NULL DEFAULT 0,
    linked_record_id TEXT,
    position INTEGER NOT NULL DEFAULT 0,
    category_id TEXT
);
CREATE TABLE plan_person (
    plan_id TEXT NOT NULL,
    person_key TEXT NOT NULL,
    holds_fund INTEGER NOT NULL DEFAULT 0,
    PRIMARY KEY (plan_id, person_key)
);
CREATE TABLE plan_fund_entry (
    id TEXT NOT NULL PRIMARY KEY,
    plan_id TEXT NOT NULL,
    person_key TEXT NOT NULL,
    cents INTEGER NOT NULL,
    settlement_id TEXT,
    created_at INTEGER NOT NULL
);
CREATE TABLE plan_fund_payment (
    record_id TEXT NOT NULL PRIMARY KEY,
    plan_id TEXT NOT NULL,
    created_at INTEGER NOT NULL
);
CREATE TABLE trip_category_plan (
    plan_id TEXT NOT NULL,
    category_id TEXT NOT NULL,
    planned_cents INTEGER NOT NULL,
    PRIMARY KEY (plan_id, category_id)
);
CREATE TABLE plan_rate (
    plan_id TEXT NOT NULL,
    currency_code TEXT NOT NULL,
    rate_micros INTEGER NOT NULL,
    PRIMARY KEY (plan_id, currency_code)
);
CREATE TABLE profile_picture (
    id INTEGER NOT NULL PRIMARY KEY CHECK (id = 1),
    avatar_index INTEGER,
    jpeg BLOB
);
CREATE TABLE recent_search (
    term TEXT NOT NULL PRIMARY KEY COLLATE NOCASE,
    searched_at INTEGER NOT NULL
);
CREATE TABLE repeat_rule (
    id TEXT NOT NULL PRIMARY KEY,
    source_record_id TEXT,
    amount_cents INTEGER NOT NULL,
    currency_code TEXT NOT NULL,
    category_id TEXT NOT NULL,
    note TEXT,
    frequency INTEGER NOT NULL,
    anchor_day INTEGER NOT NULL,
    anchor_month INTEGER,
    next_due_epoch_day INTEGER NOT NULL,
    is_active INTEGER NOT NULL DEFAULT 1,
    updated_at INTEGER NOT NULL,
    dirty INTEGER NOT NULL DEFAULT 1,
    last_synced_at INTEGER
);
CREATE TABLE settlement (
    id TEXT NOT NULL PRIMARY KEY,
    person_key TEXT NOT NULL,
    amount_cents INTEGER NOT NULL,
    currency_code TEXT NOT NULL,
    direction INTEGER NOT NULL,
    recorded_at INTEGER NOT NULL,
    note TEXT,
    updated_at INTEGER NOT NULL DEFAULT 0
);
CREATE TABLE shared_cost (
    id TEXT NOT NULL PRIMARY KEY,
    title TEXT NOT NULL,
    total_cents INTEGER NOT NULL,
    currency_code TEXT NOT NULL,
    recorded_at INTEGER NOT NULL,
    participants_json TEXT NOT NULL,
    custom_shares_json TEXT,
    is_archived INTEGER NOT NULL DEFAULT 0,
    record_as_transaction INTEGER NOT NULL DEFAULT 0,
    payer_participant_id TEXT,
    settled_participant_ids_json TEXT NOT NULL DEFAULT '[]',
    event_id TEXT,
    updated_at INTEGER NOT NULL DEFAULT 0
);
CREATE TRIGGER debt_record_stamp_insert AFTER INSERT ON debt_record
BEGIN
    UPDATE debt_record SET updated_at = CAST((julianday('now') - 2440587.5) * 86400000 AS INTEGER) WHERE id = new.id;
    DELETE FROM people_tombstone WHERE kind = 'DEBT' AND id = new.id;
END;
CREATE TRIGGER debt_record_stamp_update AFTER UPDATE OF person_name, amount_cents, currency_code, direction, due_epoch_millis, is_settled, note, recorded_at, record_as_transaction ON debt_record
BEGIN
    UPDATE debt_record SET updated_at = CAST((julianday('now') - 2440587.5) * 86400000 AS INTEGER) WHERE id = new.id;
END;
CREATE TRIGGER debt_record_tombstone AFTER DELETE ON debt_record
BEGIN
    INSERT OR REPLACE INTO people_tombstone(kind, id, deleted_at) VALUES ('DEBT', old.id, CAST((julianday('now') - 2440587.5) * 86400000 AS INTEGER));
END;
CREATE INDEX debt_record_recorded_at_idx ON debt_record(recorded_at DESC, id DESC);
CREATE INDEX finance_record_recorded_at_idx ON finance_record(recorded_at DESC, id DESC);
CREATE INDEX finance_record_tombstone_year_month_idx ON finance_record_tombstone(year_month);
CREATE TRIGGER friend_stamp_insert AFTER INSERT ON friend
BEGIN
    UPDATE friend SET updated_at = CAST((julianday('now') - 2440587.5) * 86400000 AS INTEGER) WHERE id = new.id;
    DELETE FROM people_tombstone WHERE kind = 'FRIEND' AND id = new.id;
END;
CREATE TRIGGER friend_stamp_update AFTER UPDATE OF name, name_key, avatar_index, phone, email, note ON friend
BEGIN
    UPDATE friend SET updated_at = CAST((julianday('now') - 2440587.5) * 86400000 AS INTEGER) WHERE id = new.id;
END;
CREATE TRIGGER friend_tombstone AFTER DELETE ON friend
BEGIN
    DELETE FROM friend_photo WHERE friend_id = old.id;
    INSERT OR REPLACE INTO people_tombstone(kind, id, deleted_at) VALUES ('FRIEND', old.id, CAST((julianday('now') - 2440587.5) * 86400000 AS INTEGER));
END;
CREATE TRIGGER person_alias_stamp_insert AFTER INSERT ON person_alias
BEGIN
    UPDATE person_alias SET updated_at = CAST((julianday('now') - 2440587.5) * 86400000 AS INTEGER) WHERE key_a = new.key_a AND key_b = new.key_b;
END;
CREATE TRIGGER person_alias_stamp_update AFTER UPDATE OF is_same_person ON person_alias
BEGIN
    UPDATE person_alias SET updated_at = CAST((julianday('now') - 2440587.5) * 86400000 AS INTEGER) WHERE key_a = new.key_a AND key_b = new.key_b;
END;
CREATE INDEX plan_item_plan_idx ON plan_item(plan_id);
CREATE INDEX plan_fund_entry_plan_idx ON plan_fund_entry(plan_id);
CREATE INDEX plan_fund_payment_plan_idx ON plan_fund_payment(plan_id);
CREATE TRIGGER plan_stamp_insert AFTER INSERT ON plan
BEGIN
    UPDATE plan SET updated_at = CAST((julianday('now') - 2440587.5) * 86400000 AS INTEGER) WHERE id = new.id;
    DELETE FROM people_tombstone WHERE kind = 'PLAN' AND id = new.id;
END;
CREATE TRIGGER plan_stamp_update AFTER UPDATE OF name, name_key, plan_type, start_date, end_date, currency_code, limit_cents, trip_currency_code, status, is_archived, closed_at, description ON plan
BEGIN
    UPDATE plan SET updated_at = CAST((julianday('now') - 2440587.5) * 86400000 AS INTEGER) WHERE id = new.id;
END;
CREATE TRIGGER plan_tombstone AFTER DELETE ON plan
BEGIN
    INSERT OR REPLACE INTO people_tombstone(kind, id, deleted_at) VALUES ('PLAN', old.id, CAST((julianday('now') - 2440587.5) * 86400000 AS INTEGER));
END;
CREATE TRIGGER plan_item_stamp_insert AFTER INSERT ON plan_item
BEGIN
    UPDATE plan SET updated_at = CAST((julianday('now') - 2440587.5) * 86400000 AS INTEGER) WHERE id = new.plan_id;
END;
CREATE TRIGGER plan_item_stamp_update AFTER UPDATE ON plan_item
BEGIN
    UPDATE plan SET updated_at = CAST((julianday('now') - 2440587.5) * 86400000 AS INTEGER) WHERE id = new.plan_id;
END;
CREATE TRIGGER plan_item_stamp_delete AFTER DELETE ON plan_item
BEGIN
    UPDATE plan SET updated_at = CAST((julianday('now') - 2440587.5) * 86400000 AS INTEGER) WHERE id = old.plan_id;
END;
CREATE TRIGGER plan_person_stamp_insert AFTER INSERT ON plan_person
BEGIN
    UPDATE plan SET updated_at = CAST((julianday('now') - 2440587.5) * 86400000 AS INTEGER) WHERE id = new.plan_id;
END;
CREATE TRIGGER plan_person_stamp_update AFTER UPDATE ON plan_person
BEGIN
    UPDATE plan SET updated_at = CAST((julianday('now') - 2440587.5) * 86400000 AS INTEGER) WHERE id = new.plan_id;
END;
CREATE TRIGGER plan_person_stamp_delete AFTER DELETE ON plan_person
BEGIN
    UPDATE plan SET updated_at = CAST((julianday('now') - 2440587.5) * 86400000 AS INTEGER) WHERE id = old.plan_id;
END;
CREATE TRIGGER plan_fund_entry_stamp_insert AFTER INSERT ON plan_fund_entry
BEGIN
    UPDATE plan SET updated_at = CAST((julianday('now') - 2440587.5) * 86400000 AS INTEGER) WHERE id = new.plan_id;
END;
CREATE TRIGGER plan_fund_entry_stamp_update AFTER UPDATE ON plan_fund_entry
BEGIN
    UPDATE plan SET updated_at = CAST((julianday('now') - 2440587.5) * 86400000 AS INTEGER) WHERE id = new.plan_id;
END;
CREATE TRIGGER plan_fund_entry_stamp_delete AFTER DELETE ON plan_fund_entry
BEGIN
    UPDATE plan SET updated_at = CAST((julianday('now') - 2440587.5) * 86400000 AS INTEGER) WHERE id = old.plan_id;
END;
CREATE TRIGGER plan_fund_payment_stamp_insert AFTER INSERT ON plan_fund_payment
BEGIN
    UPDATE plan SET updated_at = CAST((julianday('now') - 2440587.5) * 86400000 AS INTEGER) WHERE id = new.plan_id;
END;
CREATE TRIGGER plan_fund_payment_stamp_update AFTER UPDATE ON plan_fund_payment
BEGIN
    UPDATE plan SET updated_at = CAST((julianday('now') - 2440587.5) * 86400000 AS INTEGER) WHERE id = new.plan_id;
END;
CREATE TRIGGER plan_fund_payment_stamp_delete AFTER DELETE ON plan_fund_payment
BEGIN
    UPDATE plan SET updated_at = CAST((julianday('now') - 2440587.5) * 86400000 AS INTEGER) WHERE id = old.plan_id;
END;
CREATE TRIGGER trip_category_plan_stamp_insert AFTER INSERT ON trip_category_plan
BEGIN
    UPDATE plan SET updated_at = CAST((julianday('now') - 2440587.5) * 86400000 AS INTEGER) WHERE id = new.plan_id;
END;
CREATE TRIGGER trip_category_plan_stamp_update AFTER UPDATE ON trip_category_plan
BEGIN
    UPDATE plan SET updated_at = CAST((julianday('now') - 2440587.5) * 86400000 AS INTEGER) WHERE id = new.plan_id;
END;
CREATE TRIGGER trip_category_plan_stamp_delete AFTER DELETE ON trip_category_plan
BEGIN
    UPDATE plan SET updated_at = CAST((julianday('now') - 2440587.5) * 86400000 AS INTEGER) WHERE id = old.plan_id;
END;
CREATE TRIGGER plan_rate_stamp_insert AFTER INSERT ON plan_rate
BEGIN
    UPDATE plan SET updated_at = CAST((julianday('now') - 2440587.5) * 86400000 AS INTEGER) WHERE id = new.plan_id;
END;
CREATE TRIGGER plan_rate_stamp_update AFTER UPDATE ON plan_rate
BEGIN
    UPDATE plan SET updated_at = CAST((julianday('now') - 2440587.5) * 86400000 AS INTEGER) WHERE id = new.plan_id;
END;
CREATE TRIGGER plan_rate_stamp_delete AFTER DELETE ON plan_rate
BEGIN
    UPDATE plan SET updated_at = CAST((julianday('now') - 2440587.5) * 86400000 AS INTEGER) WHERE id = old.plan_id;
END;
CREATE INDEX repeat_rule_active_due_idx ON repeat_rule(is_active, next_due_epoch_day);
CREATE INDEX repeat_rule_source_idx ON repeat_rule(source_record_id);
CREATE TRIGGER settlement_stamp_insert AFTER INSERT ON settlement
BEGIN
    UPDATE settlement SET updated_at = CAST((julianday('now') - 2440587.5) * 86400000 AS INTEGER) WHERE id = new.id;
END;
CREATE TRIGGER settlement_stamp_update AFTER UPDATE OF person_key, amount_cents, currency_code, direction, recorded_at, note ON settlement
BEGIN
    UPDATE settlement SET updated_at = CAST((julianday('now') - 2440587.5) * 86400000 AS INTEGER) WHERE id = new.id;
END;
CREATE TRIGGER settlement_tombstone AFTER DELETE ON settlement
BEGIN
    INSERT OR REPLACE INTO people_tombstone(kind, id, deleted_at) VALUES ('SETTLEMENT', old.id, CAST((julianday('now') - 2440587.5) * 86400000 AS INTEGER));
END;
CREATE TRIGGER settlement_tombstone_clear AFTER INSERT ON settlement
BEGIN
    DELETE FROM people_tombstone WHERE kind = 'SETTLEMENT' AND id = new.id;
END;
CREATE INDEX settlement_person_idx ON settlement(person_key);
CREATE TRIGGER shared_cost_stamp_insert AFTER INSERT ON shared_cost
BEGIN
    UPDATE shared_cost SET updated_at = CAST((julianday('now') - 2440587.5) * 86400000 AS INTEGER) WHERE id = new.id;
    DELETE FROM people_tombstone WHERE kind = 'SHARED_COST' AND id = new.id;
END;
CREATE TRIGGER shared_cost_stamp_update AFTER UPDATE OF title, total_cents, currency_code, recorded_at, participants_json, custom_shares_json, is_archived, record_as_transaction, payer_participant_id, settled_participant_ids_json, event_id ON shared_cost
BEGIN
    UPDATE shared_cost SET updated_at = CAST((julianday('now') - 2440587.5) * 86400000 AS INTEGER) WHERE id = new.id;
END;
CREATE TRIGGER shared_cost_tombstone AFTER DELETE ON shared_cost
BEGIN
    INSERT OR REPLACE INTO people_tombstone(kind, id, deleted_at) VALUES ('SHARED_COST', old.id, CAST((julianday('now') - 2440587.5) * 86400000 AS INTEGER));
END;
