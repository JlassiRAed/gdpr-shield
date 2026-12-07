package io.github.jlassiraed.gdpr.core.erasure.port.out;

import io.github.jlassiraed.gdpr.core.StorageException;
import io.github.jlassiraed.gdpr.core.erasure.domain.ErasureRecord;
import java.util.List;

/** Keeps the erasure records. Every method throws {@link StorageException} if the storage fails. */
public interface ErasureRepository {

    /** Creates the record, or replaces the one with the same identifier. */
    void save(ErasureRecord record);

    /** The records whose status is not {@code COMPLETED}, oldest first. */
    List<ErasureRecord> findUnfinished();
}
