package io.github.jlassiraed.gdpr.core.erasure.application;

import io.github.jlassiraed.gdpr.core.erasure.domain.RecordCleanup;
import io.github.jlassiraed.gdpr.core.erasure.port.out.ErasedDataPurge;
import io.github.jlassiraed.gdpr.core.erasure.port.out.SubjectRecordStore;
import io.github.jlassiraed.gdpr.core.retention.port.out.RetentionHold;
import io.github.jlassiraed.gdpr.core.subject.domain.SubjectId;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;

/**
 * Removes the encrypted values of an erased subject from one store. No record is deleted, and the
 * other fields are left as they are.
 *
 * <p>The records of the subject are found through {@code @DataSubjectId} and
 * {@code @BelongsToSubject}. The purge fails, and changes nothing where the store supports it, if
 * some encrypted values cannot be reached that way.
 */
public final class ErasedValuesPurge implements ErasedDataPurge {

    private final SubjectRecordStore store;
    private final RetentionHold holds;

    public ErasedValuesPurge(SubjectRecordStore store, List<RetentionHold> holds) {
        this.store = Objects.requireNonNull(store);
        this.holds = RetentionHold.anyOf(holds);
    }

    @Override
    public boolean purge(SubjectId subjectId) {
        Set<Class<?>> types = store.storedTypes();
        List<RecordCleanup> cleanups = types.stream()
                .flatMap(type -> cleanup(type, types, subjectId).stream())
                .toList();
        return store.apply(cleanups);
    }

    private Optional<RecordCleanup> cleanup(Class<?> type, Set<Class<?>> types, SubjectId subjectId) {
        return ErasableMapping.of(type, store::storesInline, types::contains)
                .flatMap(mapping -> mapping.owner().reachableBy(store, type).criteriaFor(subjectId)
                        .map(owner -> {
                            ErasableMapping.Selection selection =
                                    mapping.select(field -> holds.holds(subjectId, type, field));
                            return new RecordCleanup(type, owner, selection.clearable(), selection.held());
                        }));
    }
}
