package io.github.jlassiraed.gdpr.core.erasure.application;

import io.github.jlassiraed.gdpr.core.erasure.domain.RecordCleanup;
import io.github.jlassiraed.gdpr.core.erasure.port.out.ErasureStep;
import io.github.jlassiraed.gdpr.core.erasure.port.out.SubjectRecordStore;
import io.github.jlassiraed.gdpr.core.subject.domain.SubjectId;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

/**
 * Removes the search fingerprints of an erased subject from one store, which destroying the key
 * leaves behind.
 *
 * <p>The records of the subject are found through {@code @DataSubjectId} and
 * {@code @BelongsToSubject}. A class with fingerprints whose owner cannot be found that way makes the
 * step fail, so that the erasure is never reported complete while fingerprints may remain.
 * Applications resolving owners otherwise must write their own step.
 */
public final class FingerprintErasure implements ErasureStep {

    private final String name;
    private final SubjectRecordStore store;

    /** @param name kept in the erasure records: keep it stable */
    public FingerprintErasure(String name, SubjectRecordStore store) {
        this.name = Objects.requireNonNull(name);
        this.store = Objects.requireNonNull(store);
    }

    @Override
    public String name() {
        return name;
    }

    @Override
    public void erase(SubjectId subjectId) {
        List<RecordCleanup> cleanups = store.storedTypes().stream()
                .flatMap(type -> cleanup(type, subjectId).stream())
                .toList();
        store.apply(cleanups);
    }

    private Optional<RecordCleanup> cleanup(Class<?> type, SubjectId subjectId) {
        return FingerprintMapping.of(type, store::storesInline)
                .flatMap(mapping -> mapping.owner().reachableBy(store, type).criteriaFor(subjectId)
                        .map(owner -> new RecordCleanup(type, owner, mapping.fingerprintPaths(), List.of())));
    }
}
