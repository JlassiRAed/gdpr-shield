package io.github.jlassiraed.gdpr.core.erasure.port.out;

import io.github.jlassiraed.gdpr.core.subject.domain.SubjectId;

/**
 * Removes the data an erased subject left behind, unreadable since their key is destroyed. It runs
 * some time after the erasure, and must be idempotent.
 */
@FunctionalInterface
public interface ErasedDataPurge {

    /**
     * @return false if values remain because of a retention hold, so that the purge is run again later
     * @throws RuntimeException if the data cannot be removed; the purge is run again later
     */
    boolean purge(SubjectId subjectId);
}
