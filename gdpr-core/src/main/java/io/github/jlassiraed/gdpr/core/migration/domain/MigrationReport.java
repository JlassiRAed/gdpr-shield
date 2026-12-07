package io.github.jlassiraed.gdpr.core.migration.domain;

import java.util.List;

/**
 * @param scanned objects read
 * @param pending objects found with data still in clear
 * @param migrated objects encrypted, saved and verified; zero on a dry run
 * @param failed cursors of the objects that could not be migrated or verified
 */
public record MigrationReport(long scanned, long pending, long migrated, List<String> failed, boolean dryRun) {

    public MigrationReport {
        failed = List.copyOf(failed);
    }
}
