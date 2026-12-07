package io.github.jlassiraed.gdpr.core.migration.application;

import static org.assertj.core.api.Assertions.assertThat;

import io.github.jlassiraed.gdpr.core.erasure.application.FakeErasureRepository;
import io.github.jlassiraed.gdpr.core.migration.domain.MigrationCandidate;
import io.github.jlassiraed.gdpr.core.migration.domain.MigrationReport;
import io.github.jlassiraed.gdpr.core.migration.port.out.MigrationCheckpoint;
import io.github.jlassiraed.gdpr.core.migration.port.out.MigrationSource;
import io.github.jlassiraed.gdpr.core.protection.application.DefaultGdpr;
import io.github.jlassiraed.gdpr.core.protection.application.FakeSubjectCipher;
import io.github.jlassiraed.gdpr.core.protection.domain.PersonalData;
import io.github.jlassiraed.gdpr.core.protection.port.in.Gdpr;
import io.github.jlassiraed.gdpr.core.subject.domain.DataSubjectId;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.IntStream;
import org.junit.jupiter.api.Test;

class MigrationTest {

    @DataSubjectId("id")
    static class Row {
        final int id;
        @PersonalData
        String email;
        // Kept in clear: it must not make the row look unmigrated.
        @PersonalData(encrypted = false)
        String country = "FR";

        Row(int id, String email) {
            this.id = id;
            this.email = email;
        }
    }

    private final Map<Integer, String> table = new HashMap<>();
    private final Map<String, String> progress = new HashMap<>();
    private final Gdpr gdpr = DefaultGdpr.builder(new FakeSubjectCipher(), new FakeErasureRepository()).build();

    private final MigrationCheckpoint checkpoint = new MigrationCheckpoint() {
        @Override
        public Optional<String> load(String migration) {
            return Optional.ofNullable(progress.get(migration));
        }

        @Override
        public void save(String migration, String cursor) {
            progress.put(migration, cursor);
        }
    };

    private final MigrationSource source = new MigrationSource() {
        @Override
        public String name() {
            return "customers";
        }

        @Override
        public List<MigrationCandidate> nextBatch(Optional<String> after, int size) {
            int last = after.map(Integer::parseInt).orElse(0);
            return table.keySet().stream()
                    .filter(id -> id > last)
                    .sorted()
                    .limit(size)
                    .map(id -> new MigrationCandidate(id.toString(), new Row(id, table.get(id))))
                    .toList();
        }

        @Override
        public void save(Object entity) {
            Row row = (Row) entity;
            table.put(row.id, row.email);
        }

        @Override
        public Object reload(String cursor) {
            int id = Integer.parseInt(cursor);
            return new Row(id, table.get(id));
        }
    };

    private final Migration migration = new Migration(gdpr, checkpoint, 2);

    @Test
    void scansThenMigratesInBatchesAndResumes() {
        IntStream.rangeClosed(1, 5).forEach(id -> table.put(id, "user" + id + "@example.com"));

        MigrationReport scan = migration.scan(source);
        assertThat(scan.pending()).isEqualTo(5);
        assertThat(table.get(1)).isEqualTo("user1@example.com");

        MigrationReport report = migration.migrate(source);
        assertThat(report.migrated()).isEqualTo(5);
        assertThat(report.failed()).isEmpty();
        assertThat(table.values()).allMatch(value -> value.startsWith("gdpr:"));
        assertThat(migration.scan(source).pending()).isZero();

        table.put(6, "late@example.com");
        assertThat(migration.migrate(source).scanned()).isEqualTo(1);
    }
}
