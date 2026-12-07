package io.github.jlassiraed.gdpr.core.erasure.port.in;

import io.github.jlassiraed.gdpr.core.erasure.domain.ErasureIncompleteException;
import io.github.jlassiraed.gdpr.core.erasure.domain.ErasureRecord;
import io.github.jlassiraed.gdpr.core.subject.domain.SubjectId;
import java.util.List;

/** Erases the data of a subject (right to erasure). */
public interface SubjectErasure {

    /**
     * Destroys the key of the subject, so that its protected data can never be read again, then runs
     * the further erasure steps. Idempotent.
     *
     * @return the record of the completed erasure
     * @throws ErasureIncompleteException if the key or a step could not be erased
     */
    ErasureRecord forget(SubjectId subjectId);

    /** Runs every unfinished erasure again, and returns their new state. */
    List<ErasureRecord> retryErasures();
}
