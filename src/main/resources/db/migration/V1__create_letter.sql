CREATE TABLE letter (
    id                 UUID        PRIMARY KEY,
    envelope           TEXT        NOT NULL,
    letter             TEXT        NOT NULL,
    access_token_hash  BYTEA       NOT NULL,
    manage_token_hash  BYTEA       NOT NULL,
    open_at            TIMESTAMPTZ NOT NULL,
    expires_at         TIMESTAMPTZ NOT NULL,
    burn_after_reading BOOLEAN     NOT NULL
);

CREATE INDEX letter_expires_at_idx ON letter (expires_at);
