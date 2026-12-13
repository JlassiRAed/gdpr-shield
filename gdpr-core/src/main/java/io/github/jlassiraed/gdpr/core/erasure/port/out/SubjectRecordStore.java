package io.github.jlassiraed.gdpr.core.erasure.port.out;

import io.github.jlassiraed.gdpr.core.StorageException;
import io.github.jlassiraed.gdpr.core.erasure.domain.RecordCleanup;
import java.lang.reflect.Field;
import java.util.List;
import java.util.Set;

/**
 * The records of the application in one store, as the erasure needs them to remove the values and
 * fingerprints an erased subject left behind. The core decides what to remove; the store only knows
 * how its technology keeps and queries the records.
 */
public interface SubjectRecordStore {

    /** Every class stored in a collection or table of its own. */
    Set<Class<?>> storedTypes();

    /** Whether the object held by this {@code @ProtectNested} field is stored inside its declaring record. */
    boolean storesInline(Field nested);

    /** Whether a query can reach the owner through a {@code @BelongsToSubject} reference to another record. */
    boolean followsReferences();

    /**
     * Applies every cleanup, as one unit of work where the store supports it, so that a failure
     * changes nothing.
     *
     * @return false if some held paths still hold a value
     * @throws StorageException if the store fails
     */
    boolean apply(List<RecordCleanup> cleanups);
}
