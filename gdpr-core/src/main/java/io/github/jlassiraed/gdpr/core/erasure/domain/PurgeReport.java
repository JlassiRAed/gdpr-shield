package io.github.jlassiraed.gdpr.core.erasure.domain;

import io.github.jlassiraed.gdpr.core.subject.domain.SubjectId;
import java.util.List;

/**
 * The outcome of one purge run.
 *
 * @param purged subjects whose data is now removed
 * @param held subjects keeping some values because of a retention hold
 * @param failed subjects whose data could not be removed
 */
public record PurgeReport(List<SubjectId> purged, List<SubjectId> held, List<SubjectId> failed) {

    public PurgeReport {
        purged = List.copyOf(purged);
        held = List.copyOf(held);
        failed = List.copyOf(failed);
    }
}
