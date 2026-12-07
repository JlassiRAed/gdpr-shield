package io.github.jlassiraed.gdpr.core.erasure.port.out;

import io.github.jlassiraed.gdpr.core.subject.domain.SubjectId;

/**
 * A cleanup to run once the key of a subject is destroyed, such as removing search indexes or data
 * held elsewhere. It must be idempotent, because it is run again on retry.
 */
public interface ErasureStep {

    /** Stable name kept in the erasure record. It must not contain personal data. */
    String name();

    void erase(SubjectId subjectId);
}
