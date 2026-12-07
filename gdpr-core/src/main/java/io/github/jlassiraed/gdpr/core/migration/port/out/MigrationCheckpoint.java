package io.github.jlassiraed.gdpr.core.migration.port.out;

import java.util.Optional;

/** Remembers how far a migration went. Persist it to resume after a restart. */
public interface MigrationCheckpoint {

    Optional<String> load(String migration);

    void save(String migration, String cursor);
}
