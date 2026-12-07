package io.github.jlassiraed.gdpr.core.retention.port.out;

import io.github.jlassiraed.gdpr.core.subject.domain.SubjectId;

/** An exception to retention periods, such as a legal hold. */
@FunctionalInterface
public interface RetentionHold {

    boolean holds(SubjectId subjectId, Class<?> type, String field);
}
