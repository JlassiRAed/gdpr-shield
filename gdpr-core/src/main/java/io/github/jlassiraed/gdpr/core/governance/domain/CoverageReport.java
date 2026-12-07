package io.github.jlassiraed.gdpr.core.governance.domain;

import java.util.List;

/**
 * @param declared the fields annotated as personal data
 * @param suspected fields, as {@code Class.field}, whose name suggests personal data but which are
 *     not annotated; a heuristic that can miss data and raise false alarms
 */
public record CoverageReport(List<PersonalFieldDescription> declared, List<String> suspected) {

    public CoverageReport {
        declared = List.copyOf(declared);
        suspected = List.copyOf(suspected);
    }
}
