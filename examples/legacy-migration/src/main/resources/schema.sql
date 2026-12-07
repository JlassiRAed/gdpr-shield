CREATE TABLE IF NOT EXISTS customer (
    id    BIGINT       PRIMARY KEY,
    -- Widened before the migration: encrypted values are longer than clear ones.
    email VARCHAR(512)
);

CREATE TABLE IF NOT EXISTS migration_progress (
    name        VARCHAR(100) PRIMARY KEY,
    last_cursor VARCHAR(100) NOT NULL
);
