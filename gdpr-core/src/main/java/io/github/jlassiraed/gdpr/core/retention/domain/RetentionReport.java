package io.github.jlassiraed.gdpr.core.retention.domain;

import java.util.List;

/**
 * @param expired the fields past their retention period, held ones included
 * @param dryRun true if nothing was removed
 */
public record RetentionReport(List<ExpiredField> expired, boolean dryRun) {

    public RetentionReport {
        expired = List.copyOf(expired);
    }
}
