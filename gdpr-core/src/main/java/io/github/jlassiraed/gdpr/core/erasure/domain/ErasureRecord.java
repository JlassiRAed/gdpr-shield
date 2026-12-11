package io.github.jlassiraed.gdpr.core.erasure.domain;

import io.github.jlassiraed.gdpr.core.subject.domain.SubjectId;
import java.time.Instant;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

/**
 * The trace of an erasure request, and the technical evidence that it was carried out. It holds no
 * personal data other than the subject identifier already kept by the tombstone.
 *
 * @param attempts how many times the erasure was run
 * @param failedSteps names of the steps that failed during the last attempt
 * @param purgedAt when the data left unreadable by the erasure was removed
 */
public record ErasureRecord(
        UUID id,
        SubjectId subjectId,
        ErasureStatus status,
        Instant requestedAt,
        Instant updatedAt,
        int attempts,
        List<String> failedSteps,
        Optional<Instant> purgedAt) {

    public ErasureRecord {
        Objects.requireNonNull(id);
        Objects.requireNonNull(subjectId);
        Objects.requireNonNull(status);
        Objects.requireNonNull(requestedAt);
        Objects.requireNonNull(updatedAt);
        failedSteps = List.copyOf(failedSteps);
        Objects.requireNonNull(purgedAt);
    }

    public static ErasureRecord requested(SubjectId subjectId, Instant now) {
        return new ErasureRecord(UUID.randomUUID(), subjectId, ErasureStatus.REQUESTED, now, now, 0, List.of(), Optional.empty());
    }

    public ErasureRecord processing(Instant now) {
        return new ErasureRecord(id, subjectId, ErasureStatus.PROCESSING, requestedAt, now, attempts + 1, List.of(), purgedAt);
    }

    public ErasureRecord finished(ErasureStatus outcome, List<String> failures, Instant now) {
        return new ErasureRecord(id, subjectId, outcome, requestedAt, now, attempts, failures, purgedAt);
    }

    public ErasureRecord purged(Instant now) {
        return new ErasureRecord(
                id, subjectId, status, requestedAt, updatedAt, attempts, failedSteps, Optional.of(now));
    }
}
