package io.github.jlassiraed.gdpr.core.migration.application;

import io.github.jlassiraed.gdpr.core.GdprException;
import io.github.jlassiraed.gdpr.core.migration.domain.MigrationCandidate;
import io.github.jlassiraed.gdpr.core.migration.domain.MigrationReport;
import io.github.jlassiraed.gdpr.core.migration.port.out.MigrationCheckpoint;
import io.github.jlassiraed.gdpr.core.migration.port.out.MigrationSource;
import io.github.jlassiraed.gdpr.core.protection.port.in.DataProtection;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

/**
 * Encrypts existing clear data, batch by batch, and checks each object by reading it back. The owner
 * of each object is found by the subject resolver. Progress is saved after each batch, so that an
 * interrupted migration resumes where it stopped; migrating an object twice has no effect.
 */
public final class Migration {

    private final DataProtection gdpr;
    private final MigrationCheckpoint checkpoint;
    private final int batchSize;

    public Migration(DataProtection gdpr, MigrationCheckpoint checkpoint, int batchSize) {
        if (batchSize < 1) {
            throw new IllegalArgumentException("A batch holds at least one object");
        }
        this.gdpr = Objects.requireNonNull(gdpr);
        this.checkpoint = Objects.requireNonNull(checkpoint);
        this.batchSize = batchSize;
    }

    /** Reports what remains to migrate, without writing anything. */
    public MigrationReport scan(MigrationSource source) {
        return walk(source, true);
    }

    public MigrationReport migrate(MigrationSource source) {
        return walk(source, false);
    }

    private MigrationReport walk(MigrationSource source, boolean dryRun) {
        long scanned = 0;
        long pending = 0;
        long migrated = 0;
        List<String> failed = new ArrayList<>();
        // A scan covers everything and leaves the saved progress alone.
        Optional<String> after = dryRun ? Optional.empty() : checkpoint.load(source.name());
        List<MigrationCandidate> batch = source.nextBatch(after, batchSize);
        while (!batch.isEmpty()) {
            for (MigrationCandidate candidate : batch) {
                scanned++;
                if (gdpr.isProtected(candidate.entity())) {
                    continue;
                }
                pending++;
                if (dryRun) {
                    continue;
                }
                if (migrate(candidate, source)) {
                    migrated++;
                } else {
                    failed.add(candidate.cursor());
                }
            }
            String last = batch.getLast().cursor();
            if (!dryRun) {
                checkpoint.save(source.name(), last);
            }
            batch = source.nextBatch(Optional.of(last), batchSize);
        }
        return new MigrationReport(scanned, pending, migrated, failed, dryRun);
    }

    // Failed objects are listed in the report, so that one of them does not stop the others.
    private boolean migrate(MigrationCandidate candidate, MigrationSource source) {
        try {
            Map<String, Object> original = gdpr.personalData(candidate.entity());
            source.save(gdpr.protect(candidate.entity()));
            Map<String, Object> stored = gdpr.personalData(gdpr.reveal(source.reload(candidate.cursor())));
            return sameValues(original, stored);
        } catch (GdprException e) {
            return false;
        }
    }

    private static boolean sameValues(Map<String, Object> original, Map<String, Object> stored) {
        return original.keySet().equals(stored.keySet())
                && original.keySet().stream()
                        .allMatch(field -> Arrays.deepEquals(
                                new Object[] {original.get(field)}, new Object[] {stored.get(field)}));
    }
}
