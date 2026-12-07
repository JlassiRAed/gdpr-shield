package io.github.jlassiraed.gdpr.core.subject.port.out;

import io.github.jlassiraed.gdpr.core.subject.domain.SubjectId;
import java.util.Optional;

/** Determines who owns the personal data of an object. */
public interface DataSubjectResolver {

    /** @return the owner, or empty if it cannot be determined; nothing is then encrypted */
    Optional<SubjectId> resolve(Object entity);
}
