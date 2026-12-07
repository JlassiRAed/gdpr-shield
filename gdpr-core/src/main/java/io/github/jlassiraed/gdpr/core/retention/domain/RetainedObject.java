package io.github.jlassiraed.gdpr.core.retention.domain;

import io.github.jlassiraed.gdpr.core.subject.domain.SubjectId;
import java.time.Instant;
import java.util.Objects;

/**
 * @param retainedSince the instant from which the retention periods of the object run
 */
public record RetainedObject(Object entity, SubjectId subjectId, Instant retainedSince) {

    public RetainedObject {
        Objects.requireNonNull(entity);
        Objects.requireNonNull(subjectId);
        Objects.requireNonNull(retainedSince);
    }
}
