package io.github.jlassiraed.gdpr.adapter.jooq.protection.application;

import io.github.jlassiraed.gdpr.core.protection.port.in.DataProtection;
import java.util.Objects;
import org.jooq.Record;
import org.jooq.RecordMapper;

/**
 * Explicit protection around jOOQ. A jOOQ converter cannot know whose data it converts, so objects
 * are protected as a whole.
 */
public final class JooqProtection {

    private final DataProtection gdpr;

    public JooqProtection(DataProtection gdpr) {
        this.gdpr = Objects.requireNonNull(gdpr);
    }

    /** Fills the record with the encrypted values of the object, which stays clear. */
    public <R extends Record> R write(Object entity, R record) {
        gdpr.protect(entity);
        try {
            record.from(entity);
            return record;
        } finally {
            gdpr.reveal(entity);
        }
    }

    /** Maps each record to a new object and decrypts it. */
    public <R extends Record, E> RecordMapper<R, E> reading(Class<E> type) {
        return record -> gdpr.reveal(record.into(type));
    }
}
