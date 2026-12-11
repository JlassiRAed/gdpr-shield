-- PostgreSQL and H2. For another database, adapt the binary column type.
CREATE TABLE IF NOT EXISTS gdpr_subject_key (
    tenant      VARCHAR(128) NOT NULL,
    subject_id  VARCHAR(128) NOT NULL,
    wrapped_key BYTEA,
    erased      BOOLEAN      NOT NULL,
    PRIMARY KEY (tenant, subject_id)
);

CREATE TABLE IF NOT EXISTS gdpr_erasure (
    id           VARCHAR(36)   PRIMARY KEY,
    tenant       VARCHAR(128)  NOT NULL,
    subject_id   VARCHAR(128)  NOT NULL,
    status       VARCHAR(32)   NOT NULL,
    requested_at TIMESTAMP WITH TIME ZONE NOT NULL,
    updated_at   TIMESTAMP WITH TIME ZONE NOT NULL,
    attempts     INTEGER       NOT NULL,
    failed_steps VARCHAR(1000) NOT NULL,
    purged_at    TIMESTAMP WITH TIME ZONE
);

-- For a table created by an earlier version.
ALTER TABLE gdpr_erasure ADD COLUMN IF NOT EXISTS purged_at TIMESTAMP WITH TIME ZONE;

-- subject_id holds a keyed fingerprint of the identifier, never the identifier itself.
CREATE TABLE IF NOT EXISTS gdpr_audit (
    occurred_at TIMESTAMP WITH TIME ZONE NOT NULL,
    action      VARCHAR(32)  NOT NULL,
    tenant      VARCHAR(128) NOT NULL,
    subject_id  VARCHAR(128) NOT NULL,
    data_type   VARCHAR(256) NOT NULL,
    successful  BOOLEAN      NOT NULL
);
