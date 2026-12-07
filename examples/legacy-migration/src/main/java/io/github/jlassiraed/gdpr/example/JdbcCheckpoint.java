package io.github.jlassiraed.gdpr.example;

import io.github.jlassiraed.gdpr.core.migration.port.out.MigrationCheckpoint;
import java.util.Optional;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

/** Keeps the progress in the database, so that a restarted migration resumes. */
@Repository
class JdbcCheckpoint implements MigrationCheckpoint {

    private final JdbcClient jdbc;

    JdbcCheckpoint(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public Optional<String> load(String migration) {
        return jdbc.sql("SELECT last_cursor FROM migration_progress WHERE name = ?")
                .param(migration)
                .query(String.class)
                .optional();
    }

    @Override
    public void save(String migration, String cursor) {
        int updated = jdbc.sql("UPDATE migration_progress SET last_cursor = ? WHERE name = ?")
                .params(cursor, migration)
                .update();
        if (updated == 0) {
            jdbc.sql("INSERT INTO migration_progress (name, last_cursor) VALUES (?, ?)")
                    .params(migration, cursor)
                    .update();
        }
    }
}
