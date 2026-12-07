package io.github.jlassiraed.gdpr.core.audit.domain;

import io.github.jlassiraed.gdpr.core.subject.domain.SubjectId;
import java.time.Instant;
import java.util.Objects;

/**
 * One operation of the library. It carries no personal data besides the subject identifier, which
 * {@link SubjectId#toString()} masks.
 *
 * @param dataType simple name of the class handled, or empty for operations on a whole subject
 */
public record AuditEvent(Instant at, AuditAction action, SubjectId subjectId, String dataType, boolean successful) {

    public AuditEvent {
        Objects.requireNonNull(at);
        Objects.requireNonNull(action);
        Objects.requireNonNull(subjectId);
        Objects.requireNonNull(dataType);
    }
}
