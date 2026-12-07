-- PostgreSQL and H2.
CREATE TABLE IF NOT EXISTS gdpr_subject_key (
    tenant      VARCHAR(128) NOT NULL,
    subject_id  VARCHAR(128) NOT NULL,
    wrapped_key BYTEA,
    erased      BOOLEAN      NOT NULL,
    PRIMARY KEY (tenant, subject_id)
);
