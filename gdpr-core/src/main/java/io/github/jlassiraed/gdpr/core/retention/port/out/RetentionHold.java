package io.github.jlassiraed.gdpr.core.retention.port.out;

import io.github.jlassiraed.gdpr.core.subject.domain.SubjectId;
import java.util.List;

/** An exception to retention periods, such as a legal hold. */
@FunctionalInterface
public interface RetentionHold {

    boolean holds(SubjectId subjectId, Class<?> type, String field);

    /** Holds a field as soon as one of the holds does; without any, nothing is held. */
    static RetentionHold anyOf(List<RetentionHold> holds) {
        List<RetentionHold> all = List.copyOf(holds);
        return (subjectId, type, field) -> all.stream().anyMatch(hold -> hold.holds(subjectId, type, field));
    }
}
