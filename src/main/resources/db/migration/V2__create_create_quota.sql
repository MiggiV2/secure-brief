-- UNLOGGED keeps client address hashes out of the WAL.
CREATE UNLOGGED TABLE create_quota (
    client_hash    BYTEA       PRIMARY KEY,
    calls          INTEGER     NOT NULL,
    window_ends_at TIMESTAMPTZ NOT NULL
);
