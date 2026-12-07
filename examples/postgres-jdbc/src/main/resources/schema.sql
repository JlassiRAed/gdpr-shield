CREATE TABLE IF NOT EXISTS customer (
    id    VARCHAR(36)  PRIMARY KEY,
    -- Encrypted values are longer than clear ones.
    email VARCHAR(512)
);
