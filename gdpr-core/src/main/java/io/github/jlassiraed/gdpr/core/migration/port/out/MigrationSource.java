package io.github.jlassiraed.gdpr.core.migration.port.out;

import io.github.jlassiraed.gdpr.core.migration.domain.MigrationCandidate;
import java.util.List;
import java.util.Optional;

/** Existing data, read in a stable order. */
public interface MigrationSource {

    /** Stable name under which progress is saved. */
    String name();

    /** @return at most {@code size} objects following the cursor, or none when finished */
    List<MigrationCandidate> nextBatch(Optional<String> after, int size);

    void save(Object entity);

    /** Reads the stored object again, to check what was written. */
    Object reload(String cursor);
}
