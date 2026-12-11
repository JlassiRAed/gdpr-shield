package io.github.jlassiraed.gdpr.core.erasure.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import io.github.jlassiraed.gdpr.core.audit.domain.AuditAction;
import io.github.jlassiraed.gdpr.core.audit.domain.AuditEvent;
import io.github.jlassiraed.gdpr.core.erasure.domain.ErasureRecord;
import io.github.jlassiraed.gdpr.core.erasure.domain.ErasureStatus;
import io.github.jlassiraed.gdpr.core.erasure.domain.PurgeReport;
import io.github.jlassiraed.gdpr.core.erasure.port.out.ErasedDataPurge;
import io.github.jlassiraed.gdpr.core.subject.domain.SubjectId;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

class ErasedDataPurgeServiceTest {

    private static final Instant NOW = Instant.parse("2026-03-01T10:00:00Z");
    private static final Duration DELAY = Duration.ofDays(30);
    private static final SubjectId SUBJECT = SubjectId.of("1");

    private final FakeErasureRepository records = new FakeErasureRepository();
    private final List<SubjectId> removed = new ArrayList<>();
    private final List<AuditEvent> events = new ArrayList<>();

    @Test
    void purgesOnceTheSubjectsErasedForLongerThanTheDelay() {
        erasedAt(SUBJECT, NOW.minus(DELAY));
        erasedAt(SubjectId.of("2"), NOW.minus(DELAY).plusSeconds(1));
        ErasedDataPurgeService service = service(removed::add);

        assertThat(service.purge().purged()).containsExactly(SUBJECT);
        assertThat(service.purge().purged()).isEmpty();
        assertThat(removed).containsExactly(SUBJECT);
        assertThat(events).extracting(AuditEvent::action).containsExactly(AuditAction.PURGE);
    }

    @Test
    void runsAgainWhileValuesAreHeld() {
        erasedAt(SUBJECT, NOW.minus(DELAY));
        ErasedDataPurgeService service = service(subject -> false);

        assertThat(service.purge()).isEqualTo(new PurgeReport(List.of(), List.of(SUBJECT), List.of()));
        assertThat(records.findPurgeable(NOW)).hasSize(1);
    }

    @Test
    void runsAgainAfterAFailure() {
        erasedAt(SUBJECT, NOW.minus(DELAY));
        ErasedDataPurgeService service = service(subject -> {
            throw new IllegalStateException("unavailable");
        });

        assertThat(service.purge().failed()).containsExactly(SUBJECT);
        assertThat(records.findPurgeable(NOW)).hasSize(1);
        assertThat(events).extracting(AuditEvent::successful).containsExactly(false);
    }

    @Test
    void refusesToRunWithoutAnyPurge() {
        assertThatThrownBy(() -> new ErasedDataPurgeService(
                        records, List.of(), List.of(), DELAY, Clock.systemUTC()))
                .isInstanceOf(IllegalArgumentException.class);
    }

    private ErasedDataPurgeService service(ErasedDataPurge purge) {
        return new ErasedDataPurgeService(
                records, List.of(purge), List.of(events::add), DELAY, Clock.fixed(NOW, ZoneOffset.UTC));
    }

    private void erasedAt(SubjectId subjectId, Instant at) {
        records.save(ErasureRecord.requested(subjectId, at)
                .processing(at)
                .finished(ErasureStatus.COMPLETED, List.of(), at));
    }
}
