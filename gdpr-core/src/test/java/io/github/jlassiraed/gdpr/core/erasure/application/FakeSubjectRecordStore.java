package io.github.jlassiraed.gdpr.core.erasure.application;

import io.github.jlassiraed.gdpr.core.erasure.domain.RecordCleanup;
import io.github.jlassiraed.gdpr.core.erasure.port.out.SubjectRecordStore;
import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/** Keeps the cleanups it is given instead of applying them. Every nested object is stored inline. */
final class FakeSubjectRecordStore implements SubjectRecordStore {

    final List<RecordCleanup> applied = new ArrayList<>();
    private final Set<Class<?>> types;
    private final boolean followsReferences;
    boolean heldValuesRemain;

    FakeSubjectRecordStore(boolean followsReferences, Class<?>... types) {
        this.types = Set.of(types);
        this.followsReferences = followsReferences;
    }

    @Override
    public Set<Class<?>> storedTypes() {
        return types;
    }

    @Override
    public boolean storesInline(Field nested) {
        return true;
    }

    @Override
    public boolean followsReferences() {
        return followsReferences;
    }

    @Override
    public boolean apply(List<RecordCleanup> cleanups) {
        applied.addAll(cleanups);
        return !heldValuesRemain;
    }
}
