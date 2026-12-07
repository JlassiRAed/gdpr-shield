package io.github.jlassiraed.gdpr.core.migration.domain;

import java.util.Objects;

/**
 * An existing object to migrate.
 *
 * @param cursor position of the object in the source, from which a migration can resume. It appears
 *     in reports: it must not be personal data.
 */
public record MigrationCandidate(String cursor, Object entity) {

    public MigrationCandidate {
        Objects.requireNonNull(cursor);
        Objects.requireNonNull(entity);
    }
}
