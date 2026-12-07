package io.github.jlassiraed.gdpr.core.key.port.out;

import io.github.jlassiraed.gdpr.core.KeyManagementException;
import io.github.jlassiraed.gdpr.core.key.domain.SubjectErasedException;
import io.github.jlassiraed.gdpr.core.key.domain.WrappedKey;
import io.github.jlassiraed.gdpr.core.subject.domain.SubjectId;
import java.util.Optional;

/**
 * Stores one wrapped data key per subject, and remembers erased subjects (tombstones).
 *
 * <p>Implementations must be thread-safe and isolate tenants. Every method throws
 * {@link KeyManagementException} if the storage fails.
 */
public interface SubjectKeyRepository {

    /**
     * @return the key, or empty if the subject never had one
     * @throws SubjectErasedException if the subject was erased
     */
    Optional<WrappedKey> find(SubjectId subjectId);

    /**
     * Atomically stores the key unless the subject already has one.
     *
     * @return the key now stored, which may differ from the candidate after a concurrent call
     * @throws SubjectErasedException if the subject was erased
     */
    WrappedKey saveIfAbsent(SubjectId subjectId, WrappedKey candidate);

    /** Deletes the key and records the tombstone, even if there was no key. Idempotent. */
    void destroy(SubjectId subjectId);
}
